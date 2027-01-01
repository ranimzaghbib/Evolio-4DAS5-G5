<#
  Arrête Evolio proprement, SANS rien supprimer.

    .\stop-evolio.ps1             arrête le site, Keycloak et Mailpit (conteneurs et volume conservés)
    .\stop-evolio.ps1 -Services   arrête aussi les services lancés par « start-evolio.ps1 -Services »

  Les services lancés depuis IntelliJ ne sont pas touchés : arrêtez-les dans IntelliJ.
  Ne jamais utiliser « docker compose down -v » : cela effacerait le realm et les utilisateurs.
#>
[CmdletBinding()]
param([switch]$Services)

$ErrorActionPreference = 'Continue'
$Root    = $PSScriptRoot
$Compose = Join-Path $Root 'Backend\keycloak\docker-compose.yml'
$PidFile = Join-Path $Root '.evolio-services.pid'

if (Test-Path $PidFile) {
  $keep = @()
  foreach ($line in Get-Content $PidFile) {
    $name, $id = $line -split '=', 2
    # Le site est toujours arrêté ; les services Spring Boot seulement avec -Services
    if ($name -ne 'Site' -and -not $Services) { $keep += $line; continue }
    if (Get-Process -Id $id -ErrorAction SilentlyContinue) {
      taskkill /T /F /PID $id 2>$null | Out-Null   # la fenêtre et le processus Java qu'elle a lancé
      Write-Host "  [OK] $name arrêté." -ForegroundColor Green
    }
  }
  if ($keep.Count) { Set-Content -Path $PidFile -Value $keep } else { Remove-Item $PidFile }
}

docker info --format '{{.ServerVersion}}' 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
  Write-Host "  [OK] Docker Desktop n'est pas lancé : Keycloak est déjà arrêté." -ForegroundColor Green
  exit 0
}
# "stop" (et non "down") : les conteneurs et le volume restent, rien n'est effacé.
docker compose -f $Compose stop
if ($LASTEXITCODE -eq 0) {
  Write-Host '  [OK] Keycloak et Mailpit sont arrêtés. Données conservées. Relancer : .\start-evolio.ps1' -ForegroundColor Green
} else {
  Write-Host "  [ERREUR] docker compose stop a échoué." -ForegroundColor Red
  exit 1
}
