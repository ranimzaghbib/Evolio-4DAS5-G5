# Turns on the Evolio login window and account creation on an existing realm.
# Run from this folder while Keycloak is running:  .\setup-login.ps1
$ErrorActionPreference = 'Stop'
$vars = @{}
Get-Content (Join-Path $PSScriptRoot '.env') | Where-Object { $_ -match '^\s*([^#=]+)=(.*)$' } |
  ForEach-Object { $vars[$Matches[1].Trim()] = $Matches[2].Trim() }
$secret = $vars['KEYCLOAK_REGISTRATION_SECRET']
if (-not $secret) { $secret = 'evolio-dev-registration-secret' }

docker cp (Join-Path $PSScriptRoot 'setup-login.sh') evolio-keycloak:/tmp/setup-login.sh
docker exec -e KC_USER=$($vars['KEYCLOAK_ADMIN_USERNAME']) -e KC_PASS=$($vars['KEYCLOAK_ADMIN_PASSWORD']) -e REG_SECRET=$secret evolio-keycloak bash /tmp/setup-login.sh
if ($LASTEXITCODE -ne 0) { Write-Error "Echec. Keycloak est-il lance ? Le mot de passe admin de .env est-il toujours le bon ?" }
