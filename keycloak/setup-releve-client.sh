#!/usr/bin/env bash
# Creates/updates the RELEVE_SERVICE role and the confidential releve-service client in a Keycloak realm.
# Required env: KEYCLOAK_ADMIN, KEYCLOAK_ADMIN_PASSWORD (defaults: admin/admin for local dev).
# Optional env: KEYCLOAK_URL (http://localhost:8180), KEYCLOAK_REALM (ebank-app-realm),
#               RELEVE_CLIENT_ID (releve-service), RELEVE_CLIENT_SECRET (generated if omitted on first create).
set -euo pipefail

KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8180}"
KEYCLOAK_REALM="${KEYCLOAK_REALM:-ebank-app-realm}"
KEYCLOAK_ADMIN="${KEYCLOAK_ADMIN:-admin}"
KEYCLOAK_ADMIN_PASSWORD="${KEYCLOAK_ADMIN_PASSWORD:-admin}"
RELEVE_CLIENT_ID="${RELEVE_CLIENT_ID:-releve-service}"
RELEVE_ROLE="${RELEVE_ROLE:-RELEVE_SERVICE}"

SECRET_PROVIDED=0
if [[ -n "${RELEVE_CLIENT_SECRET:-}" ]]; then
  SECRET_PROVIDED=1
fi

REALM_API="$KEYCLOAK_URL/admin/realms/$KEYCLOAK_REALM"

TOKEN=$(curl -sf -X POST "$KEYCLOAK_URL/realms/master/protocol/openid-connect/token" \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode 'client_id=admin-cli' \
  --data-urlencode "username=$KEYCLOAK_ADMIN" \
  --data-urlencode "password=$KEYCLOAK_ADMIN_PASSWORD" \
  --data-urlencode 'grant_type=password' \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')

auth_header="Authorization: Bearer $TOKEN"

# 1. Realm role RELEVE_SERVICE
ROLE_STATUS=$(curl -s -o /dev/null -w '%{http_code}' -H "$auth_header" "$REALM_API/roles/$RELEVE_ROLE")
if [[ "$ROLE_STATUS" == "404" ]]; then
  curl -sf -X POST "$REALM_API/roles" -H "$auth_header" -H 'Content-Type: application/json' \
    -d "{\"name\":\"$RELEVE_ROLE\"}" >/dev/null
  echo "Created realm role $RELEVE_ROLE"
else
  echo "Realm role $RELEVE_ROLE already exists"
fi

# 2. Confidential client with client-credentials (service accounts)
CLIENT_UUID=$(curl -sf -H "$auth_header" "$REALM_API/clients?clientId=$RELEVE_CLIENT_ID" \
  | python3 -c 'import json,sys; clients=json.load(sys.stdin); print(clients[0]["id"] if clients else "")')

GENERATED_SECRET=0
if [[ -z "$CLIENT_UUID" ]]; then
  if [[ "$SECRET_PROVIDED" == "0" ]]; then
    RELEVE_CLIENT_SECRET=$(python3 -c 'import secrets; print(secrets.token_urlsafe(32))')
    GENERATED_SECRET=1
  fi
  CREATE_BODY=$(python3 -c 'import json,sys
print(json.dumps({
  "clientId": sys.argv[1],
  "enabled": True,
  "protocol": "openid-connect",
  "publicClient": False,
  "serviceAccountsEnabled": True,
  "standardFlowEnabled": False,
  "directAccessGrantsEnabled": False,
  "clientAuthenticatorType": "client-secret",
  "secret": sys.argv[2]
}))' "$RELEVE_CLIENT_ID" "$RELEVE_CLIENT_SECRET")
  curl -sf -X POST "$REALM_API/clients" -H "$auth_header" -H 'Content-Type: application/json' \
    -d "$CREATE_BODY" >/dev/null
  CLIENT_UUID=$(curl -sf -H "$auth_header" "$REALM_API/clients?clientId=$RELEVE_CLIENT_ID" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)[0]["id"])')
  echo "Created client $RELEVE_CLIENT_ID"
else
  CLIENT_REPR=$(curl -sf -H "$auth_header" "$REALM_API/clients/$CLIENT_UUID")
  UPDATED_REPR=$(printf '%s' "$CLIENT_REPR" | python3 -c 'import json,sys
client = json.load(sys.stdin)
client["enabled"] = True
client["publicClient"] = False
client["serviceAccountsEnabled"] = True
client["standardFlowEnabled"] = False
client["directAccessGrantsEnabled"] = False
client["clientAuthenticatorType"] = "client-secret"
if len(sys.argv) > 1:
    client["secret"] = sys.argv[1]
print(json.dumps(client))' $([[ "$SECRET_PROVIDED" == "1" ]] && printf '%s' "$RELEVE_CLIENT_SECRET"))
  curl -sf -X PUT "$REALM_API/clients/$CLIENT_UUID" -H "$auth_header" -H 'Content-Type: application/json' \
    -d "$UPDATED_REPR" >/dev/null
  echo "Updated client $RELEVE_CLIENT_ID"
fi

# 3. Assign RELEVE_SERVICE to the client's service account
SERVICE_ACCOUNT_ID=$(curl -sf -H "$auth_header" "$REALM_API/clients/$CLIENT_UUID/service-account-user" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])')
ROLE_REPR=$(curl -sf -H "$auth_header" "$REALM_API/roles/$RELEVE_ROLE" | python3 -c 'import json,sys; print(json.dumps([json.load(sys.stdin)]))')
curl -sf -X POST "$REALM_API/users/$SERVICE_ACCOUNT_ID/role-mappings/realm" \
  -H "$auth_header" -H 'Content-Type: application/json' -d "$ROLE_REPR" >/dev/null
echo "Assigned role $RELEVE_ROLE to service account of $RELEVE_CLIENT_ID"

if [[ "$GENERATED_SECRET" == "1" ]]; then
  echo "Generated client secret; add this line to .env (never commit it):"
  echo "RELEVE_CLIENT_SECRET=$RELEVE_CLIENT_SECRET"
else
  echo "Client secret unchanged. Ensure RELEVE_CLIENT_SECRET in .env matches the client's secret."
fi
