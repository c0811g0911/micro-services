#!/usr/bin/env bash
# Usage: ./get-token.sh [username] [password]
# Fetches an access token from Keycloak via the Resource Owner Password
# Credentials grant (fine for a demo / curl walkthrough; never use ROPC in production).
set -euo pipefail

USERNAME="${1:-alice}"
PASSWORD="${2:-alice123}"
KC_URL="http://localhost:8080"
REALM="microservices-demo"
CLIENT_ID="microservices-client"

curl -s -X POST \
  "${KC_URL}/realms/${REALM}/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "grant_type=password" \
  -d "client_id=${CLIENT_ID}" \
  -d "username=${USERNAME}" \
  -d "password=${PASSWORD}" \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['access_token'])"
