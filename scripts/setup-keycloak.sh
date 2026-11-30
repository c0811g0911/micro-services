#!/usr/bin/env bash
# Configures Keycloak for the demo: a realm, one public client, two realm roles
# and two demo users. Safe to re-run (creation steps ignore "already exists" errors).
set -euo pipefail

KC_URL="http://localhost:8080"
REALM="microservices-demo"
CLIENT_ID="microservices-client"
KCADM="/opt/keycloak/bin/kcadm.sh"

echo "Waiting for Keycloak at ${KC_URL} ..."
until curl -sf "${KC_URL}/realms/master" > /dev/null; do
  sleep 2
  echo "  still waiting..."
done
echo "Keycloak is up."

docker exec keycloak ${KCADM} config credentials \
  --server "${KC_URL}" --realm master --user admin --password admin

echo "Creating realm '${REALM}'..."
docker exec keycloak ${KCADM} create realms \
  -s realm="${REALM}" -s enabled=true 2>/dev/null || echo "  (realm already exists, skipping)"

echo "Creating client '${CLIENT_ID}'..."
docker exec keycloak ${KCADM} create clients -r "${REALM}" \
  -s clientId="${CLIENT_ID}" \
  -s publicClient=true \
  -s directAccessGrantsEnabled=true \
  -s standardFlowEnabled=true \
  -s 'redirectUris=["*"]' \
  -s 'webOrigins=["*"]' 2>/dev/null || echo "  (client already exists, skipping)"

echo "Creating realm roles USER / ADMIN..."
docker exec keycloak ${KCADM} create roles -r "${REALM}" -s name=USER 2>/dev/null || true
docker exec keycloak ${KCADM} create roles -r "${REALM}" -s name=ADMIN 2>/dev/null || true

echo "Creating user 'alice' (role USER)..."
# email/firstName/lastName are required: Keycloak's declarative User Profile (24+)
# silently injects a VERIFY_PROFILE required action otherwise, which then fails the
# Resource Owner Password grant with a cryptic "Account is not fully set up".
docker exec keycloak ${KCADM} create users -r "${REALM}" \
  -s username=alice -s enabled=true \
  -s email=alice@example.com -s firstName=Alice -s lastName=Demo -s emailVerified=true 2>/dev/null || true
docker exec keycloak ${KCADM} set-password -r "${REALM}" --username alice --new-password alice123
docker exec keycloak ${KCADM} add-roles -r "${REALM}" --uusername alice --rolename USER

echo "Creating user 'admin-user' (roles USER + ADMIN)..."
docker exec keycloak ${KCADM} create users -r "${REALM}" \
  -s username=admin-user -s enabled=true \
  -s email=admin-user@example.com -s firstName=Admin -s lastName=Demo -s emailVerified=true 2>/dev/null || true
docker exec keycloak ${KCADM} set-password -r "${REALM}" --username admin-user --new-password admin123
docker exec keycloak ${KCADM} add-roles -r "${REALM}" --uusername admin-user --rolename USER
docker exec keycloak ${KCADM} add-roles -r "${REALM}" --uusername admin-user --rolename ADMIN

echo ""
echo "Done. Realm '${REALM}' is ready:"
echo "  - admin console: ${KC_URL}/admin  (admin / admin)"
echo "  - realm issuer:  ${KC_URL}/realms/${REALM}"
echo "  - client:        ${CLIENT_ID} (public, direct access grants enabled)"
echo "  - users:         alice/alice123 (USER), admin-user/admin123 (USER + ADMIN)"
