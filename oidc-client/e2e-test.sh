#!/bin/bash
# End-to-end OIDC flow test against the dockerized Ianus + oidc-client.
set -euo pipefail

JAR=/tmp/ianus_jar
BASE=http://localhost:8080
CLIENT=http://localhost:9009
rm -f "$JAR"

step() { echo; echo "=== $1 ==="; }

step "0. register user (idempotent)"
curl -s -c "$JAR" -b "$JAR" -H "User-Agent: curl-e2e" -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"password123"}' \
  -w "HTTP %{http_code}\n" "$BASE/api/v1/register" || true

step "1. client /login -> authorize URL"
AUTH_URL=$(curl -s -c "$JAR" -b "$JAR" -o /dev/null -w "%{redirect_url}" "$CLIENT/login")
echo "$AUTH_URL"

step "2. GET authorize (no session) -> login?returnTo=..."
LOGIN_URL=$(curl -s -c "$JAR" -b "$JAR" -o /dev/null -w "%{redirect_url}" "$AUTH_URL")
echo "$LOGIN_URL"

step "3. POST /api/v1/login"
curl -s -c "$JAR" -b "$JAR" -H "User-Agent: curl-e2e" -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"password123"}' \
  -w "\nHTTP %{http_code}\n" "$BASE/api/v1/login"

step "4. GET authorize again (session) -> consent"
CONSENT_URL=$(curl -s -c "$JAR" -b "$JAR" -o /dev/null -w "%{redirect_url}" "$AUTH_URL")
echo "$CONSENT_URL"

step "5. POST /api/v1/connect/authorize {intent} -> client callback"
INTENT=$(python3 -c "import sys,urllib.parse as u; print(u.parse_qs(u.urlparse(sys.argv[1]).query)['intent'][0])" "$CONSENT_URL")
CB_URL=$(curl -s -c "$JAR" -b "$JAR" -H "Content-Type: application/json" \
  -d "{\"intent\":\"$INTENT\"}" \
  -o /dev/null -w "%{redirect_url}" "$BASE/api/v1/connect/authorize")
echo "$CB_URL"

step "6. GET client /callback (token exchange, id_token validation, userinfo)"
curl -s -c "$JAR" -b "$JAR" "$CB_URL" | sed -n '1,40p'