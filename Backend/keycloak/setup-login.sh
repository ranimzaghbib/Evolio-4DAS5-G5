#!/usr/bin/env bash
# Runs inside the Keycloak container (see setup-login.ps1).
# Turns on the Evolio login window and the account creation from the site
# on a realm that already exists. Safe to run several times.
set -euo pipefail
K=/opt/keycloak/bin/kcadm.sh
R=Evolio

$K config credentials --server http://localhost:8080 --realm master \
  --user "$KC_USER" --password "$KC_PASS" >/dev/null

# 1. Login window: email + password sent to Keycloak by the site
FRONT=$($K get clients -r $R -q clientId=evolio-frontend --fields id --format csv --noquotes)
$K update "clients/$FRONT" -r $R -s directAccessGrantsEnabled=true
echo "evolio-frontend: direct access grants on"

# 2. Account creation: UserService creates users with this client
REG=$($K get clients -r $R -q clientId=evolio-registration --fields id --format csv --noquotes)
if [ -z "$REG" ]; then
  $K create clients -r $R -s clientId=evolio-registration -s name="Evolio registration (UserService)" \
    -s enabled=true -s publicClient=false -s serviceAccountsEnabled=true \
    -s standardFlowEnabled=false -s directAccessGrantsEnabled=false -s secret="$REG_SECRET"
  echo "evolio-registration: created"
else
  $K update "clients/$REG" -r $R -s secret="$REG_SECRET"
  echo "evolio-registration: secret updated"
fi
$K add-roles -r $R --uusername service-account-evolio-registration \
  --cclientid realm-management --rolename manage-users
echo "evolio-registration: role manage-users"

# Keycloak 26.8.2+: the admin API only accepts tokens with the kc-admin-api scope
REG=$($K get clients -r $R -q clientId=evolio-registration --fields id --format csv --noquotes)
SCOPE=$($K get client-scopes -r $R --fields id,name --format csv --noquotes | grep ',kc-admin-api$' | cut -d, -f1 || true)
if [ -n "$SCOPE" ]; then
  $K update "clients/$REG/default-client-scopes/$SCOPE" -r $R
  echo "evolio-registration: scope kc-admin-api"
fi
