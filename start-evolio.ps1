<#
  Démarre l'infrastructure Evolio et vérifie que tout est prêt.

    .\start-evolio.ps1             Docker, Keycloak, Mailpit, MySQL + vérification d'Eureka, UserService, Gateway
    .\start-evolio.ps1 -Services   lance aussi Eureka, UserService et la Gateway (une fenêtre chacun)

  Ne reconstruit rien et ne supprime rien : les conteneurs existants sont réutilisés,
  le volume Keycloak (realm, utilisateurs) est conservé.
  Pour arrêter : .\stop-evolio.ps1
#>
[CmdletBinding()]
param(
  [switch]$Services,
  [int]$TimeoutSeconds = 180
)

# Les erreurs des commandes docker sont gérées à la main (Windows PowerShell 5.1
# transforme sinon le moindre message sur stderr en erreur bloquante).
$ErrorActionPreference = 'Continue'
$Root        = $PSScriptRoot
$KeycloakDir = Join-Path $Root 'Backend\keycloak'
$Compose     = Join-Path $KeycloakDir 'docker-compose.yml'
$Issuer      = 'http://localhost:9090/realms/Evolio'
$PidFile     = Join-Path $Root '.evolio-services.pid'

function Write-Step([string]$Text) { Write-Host ''; Write-Host "==> $Text" -ForegroundColor Cyan }
function Write-Ok([string]$Text)   { Write-Host "  [OK] $Text" -ForegroundColor Green }
function Write-Note([string]$Text) { Write-Host "  [!]  $Text" -ForegroundColor Yellow }
function Stop-WithError([string]$Text) {
  Write-Host ''
  Write-Host "  [ERREUR] $Text" -ForegroundColor Red
  Write-Host ''
  exit 1
}

function Test-Port([int]$Port) {
  $client = New-Object System.Net.Sockets.TcpClient
  try { return $client.ConnectAsync('127.0.0.1', $Port).Wait(700) -and $client.Connected }
  catch { return $false }
  finally { $client.Dispose() }
}

# Répète $Test jusqu'à ce qu'il renvoie vrai, au plus $Seconds secondes
function Wait-Until([scriptblock]$Test, [int]$Seconds, [string]$What) {
  $deadline = (Get-Date).AddSeconds($Seconds)
  Write-Host "  ... $What" -NoNewline
  while ((Get-Date) -lt $deadline) {
    if (& $Test) { Write-Host ' prêt.'; return $true }
    Write-Host '.' -NoNewline
    Start-Sleep -Seconds 2
  }
  Write-Host ''
  return $false
}

function Test-Docker {
  docker info --format '{{.ServerVersion}}' 2>$null | Out-Null
  return ($LASTEXITCODE -eq 0)
}

Write-Host ''
Write-Host '  Evolio - démarrage' -ForegroundColor White
Write-Host '  ------------------'

# ---------------------------------------------------------------- 1. Docker
Write-Step 'Docker Desktop'
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
  Stop-WithError "Docker n'est pas installé (commande 'docker' introuvable). Installez Docker Desktop."
}
if (Test-Docker) {
  Write-Ok 'Docker Desktop est lancé.'
} else {
  $exe = @(
    (Join-Path $env:LOCALAPPDATA 'Programs\DockerDesktop\Docker Desktop.exe'),
    (Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe')
  ) | Where-Object { Test-Path $_ } | Select-Object -First 1
  if (-not $exe) { Stop-WithError "Docker Desktop n'est pas lancé. Ouvrez-le, attendez « Engine running », puis relancez ce script." }
  Write-Note "Docker Desktop n'est pas lancé : démarrage..."
  Start-Process -FilePath $exe
  if (-not (Wait-Until { Test-Docker } $TimeoutSeconds 'attente du moteur Docker')) {
    Stop-WithError "Docker Desktop ne répond pas après $TimeoutSeconds s. Ouvrez-le et vérifiez qu'il affiche « Engine running »."
  }
  Write-Ok 'Docker Desktop est lancé.'
}

# ---------------------------------------------------------------- 2. Keycloak + Mailpit
Write-Step 'Keycloak (port 9090) et Mailpit (port 8025)'
$envFile = Join-Path $KeycloakDir '.env'
if (-not (Test-Path $envFile)) {
  Copy-Item (Join-Path $KeycloakDir '.env.example') $envFile
  Write-Note 'Backend\keycloak\.env manquait : copié depuis .env.example (utilisé seulement au tout premier démarrage).'
}

# "up -d" réutilise les conteneurs existants (aucune reconstruction) ; "--wait"
# attend que le contrôle de santé de Keycloak (/health/ready) réponde.
docker compose -f $Compose up -d --wait --wait-timeout $TimeoutSeconds
if ($LASTEXITCODE -ne 0) {
  Write-Host ''
  docker compose -f $Compose ps
  Write-Host ''
  Write-Host '  Dernières lignes du journal Keycloak :' -ForegroundColor Yellow
  docker logs --tail 25 evolio-keycloak 2>&1 | ForEach-Object { Write-Host "    $_" }
  Stop-WithError "Keycloak n'est pas devenu prêt en $TimeoutSeconds s (voir le journal ci-dessus). Le port 9090 est-il pris par un autre programme ?"
}
$health = docker inspect evolio-keycloak --format '{{.State.Health.Status}}' 2>$null
Write-Ok "Conteneur evolio-keycloak : $health (redémarre tout seul avec Docker)."

# ---------------------------------------------------------------- 3. Realm Evolio
Write-Step 'Realm Evolio'
try {
  $oidc = Invoke-RestMethod -Uri "$Issuer/.well-known/openid-configuration" -TimeoutSec 10
} catch {
  $code = $null
  if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode }
  if ($code -eq 404) { Stop-WithError "Keycloak répond mais le realm 'Evolio' n'existe pas. Vérifiez Backend\keycloak\import\Evolio-realm.json." }
  Stop-WithError "Le realm Evolio ne répond pas : $($_.Exception.Message)"
}
if ($oidc.issuer -ne $Issuer) {
  Stop-WithError "Issuer inattendu : $($oidc.issuer) (attendu : $Issuer). Vérifiez KC_HOSTNAME dans docker-compose.yml."
}
Write-Ok "OpenID Connect disponible : $Issuer"

# Le client evolio-frontend accepte-t-il la connexion par formulaire ?
# (faux compte : Keycloak répond "invalid_grant" si le client est bien configuré)
try {
  Invoke-RestMethod -Method Post -Uri $oidc.token_endpoint -TimeoutSec 10 -Body @{
    client_id = 'evolio-frontend'; grant_type = 'password'; username = 'verification-demarrage'; password = 'x'
  } | Out-Null
} catch {
  $detail = $_.ErrorDetails.Message
  if ($detail -match 'invalid_grant') { Write-Ok 'Client evolio-frontend : connexion par formulaire active.' }
  elseif ($detail -match 'unauthorized_client') { Write-Note "evolio-frontend : « Direct access grants » désactivé. Lancez Backend\keycloak\setup-login.ps1." }
  elseif ($detail -match 'invalid_client') { Write-Note "Le client evolio-frontend n'existe pas dans le realm Evolio." }
  else { Write-Note "Vérification du client evolio-frontend impossible : $($_.Exception.Message)" }
}

# ---------------------------------------------------------------- 4. MySQL (XAMPP)
Write-Step 'MySQL (port 3306)'
if (Test-Port 3306) {
  Write-Ok 'MySQL est lancé.'
} else {
  $xampp = 'C:\xampp'
  $mysqld = Join-Path $xampp 'mysql\bin\mysqld.exe'
  if (Test-Path $mysqld) {
    Write-Note "MySQL n'est pas lancé : démarrage de MySQL (XAMPP)..."
    Start-Process -FilePath $mysqld -ArgumentList "--defaults-file=$xampp\mysql\bin\my.ini", '--standalone' -WorkingDirectory $xampp -WindowStyle Hidden
    if (Wait-Until { Test-Port 3306 } 40 'attente de MySQL') { Write-Ok 'MySQL est lancé.' }
    else { Write-Note "MySQL ne démarre pas : ouvrez XAMPP Control Panel et cliquez sur Start (MySQL)." }
  } else {
    Write-Note "MySQL n'est pas lancé. Démarrez-le (XAMPP Control Panel > MySQL > Start) : UserService en a besoin."
  }
}

# ---------------------------------------------------------------- 5. Services Spring Boot
$apps = @(
  @{ Name = 'Eureka';      Port = 8761; Dir = 'Backend\eureka-server' },
  @{ Name = 'UserService'; Port = 8081; Dir = 'Backend\UserService' },
  @{ Name = 'Gateway';     Port = 8090; Dir = 'Backend\Gateway' }
)

if ($Services) {
  Write-Step 'Services Spring Boot'
  if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) { Stop-WithError "Maven (mvn) est introuvable dans le PATH." }
  foreach ($app in $apps) {
    if (Test-Port $app.Port) { Write-Ok "$($app.Name) tourne déjà (port $($app.Port))."; continue }
    $dir = Join-Path $Root $app.Dir
    $title = "Evolio - $($app.Name)"
    $cmd = "`$host.UI.RawUI.WindowTitle = '$title'; Set-Location -LiteralPath '$dir'; mvn spring-boot:run"
    $proc = Start-Process powershell -ArgumentList '-NoExit', '-NoProfile', '-Command', $cmd -PassThru
    Add-Content -Path $PidFile -Value "$($app.Name)=$($proc.Id)"
    if (-not (Wait-Until { Test-Port $app.Port } $TimeoutSeconds "démarrage de $($app.Name) (port $($app.Port))")) {
      Stop-WithError "$($app.Name) ne démarre pas : regardez sa fenêtre « $title »."
    }
    Write-Ok "$($app.Name) est lancé (port $($app.Port))."
  }
} else {
  Write-Step 'Services Spring Boot (lancés depuis IntelliJ)'
  foreach ($app in $apps) {
    if (Test-Port $app.Port) { Write-Ok "$($app.Name) tourne (port $($app.Port))." }
    else { Write-Note "$($app.Name) n'est pas lancé (port $($app.Port)). Lancez-le dans IntelliJ, ou relancez ce script avec -Services." }
  }
}

# ---------------------------------------------------------------- 6. Site
Write-Step 'Site (port 5500)'
if (Test-Port 5500) {
  Write-Ok 'Le site est déjà servi sur http://localhost:5500 (Live Server ou autre).'
} else {
  # Petit serveur web pour les fichiers du dossier Frontend, sans fenêtre.
  $python = Get-Command python -ErrorAction SilentlyContinue
  if (-not $python) { $python = Get-Command py -ErrorAction SilentlyContinue }
  if (-not $python) {
    Write-Note "Python est introuvable : ouvrez le dossier Frontend avec Live Server (port 5500)."
  } else {
    $site = Start-Process -FilePath $python.Source -ArgumentList '-m', 'http.server', '5500', '--bind', '127.0.0.1', '-d', (Join-Path $Root 'Frontend') -WindowStyle Hidden -PassThru
    Add-Content -Path $PidFile -Value "Site=$($site.Id)"
    if (Wait-Until { Test-Port 5500 } 20 'démarrage du site') { Write-Ok 'Le site est servi sur http://localhost:5500' }
    else { Write-Note "Le site ne démarre pas : ouvrez le dossier Frontend avec Live Server (port 5500)." }
  }
}

# ---------------------------------------------------------------- Rappel Docker Desktop
$settings = Join-Path $env:APPDATA 'Docker\settings-store.json'
if (Test-Path $settings) {
  try {
    if ((Get-Content $settings -Raw | ConvertFrom-Json).AutoStart -eq $false) {
      Write-Host ''
      Write-Note "Docker Desktop ne démarre pas avec Windows. Pour que Keycloak redémarre seul après un redémarrage du PC :"
      Write-Host '       Docker Desktop > Settings > General > « Start Docker Desktop when you sign in to your computer »'
    }
  } catch { }
}

Write-Host ''
Write-Host '  Evolio est prêt :' -ForegroundColor Green
Write-Host '    Site                 http://localhost:5500/homepage/index.html'
Write-Host '    Keycloak (admin)     http://localhost:9090/admin'
Write-Host '    Emails de test       http://localhost:8025'
Write-Host '    Eureka               http://localhost:8761'
Write-Host ''
