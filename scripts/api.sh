#!/usr/bin/env bash
#
# Calls the Flexora API with login and CSRF handled for you.
#
#   scripts/api.sh GET  /api/events
#   scripts/api.sh POST /api/participants '{"firstName":"נועה","phone":"0501234567","gender":"FEMALE"}'
#   scripts/api.sh PATCH "/api/invitations/1?status=CONFIRMED"
#
# Override with environment variables when needed:
#   FLEXORA_USER=operator FLEXORA_PASS=operator123456 scripts/api.sh GET /api/events
#
# Nothing is kept between runs: it logs in every time and throws the cookie jar
# away on exit, so there is no stale token to chase.

set -euo pipefail

BASE="${FLEXORA_API:-http://localhost:8080}"
USERNAME="${FLEXORA_USER:-admin}"
PASSWORD="${FLEXORA_PASS:-admin123456}"

METHOD="${1:-GET}"
ENDPOINT="${2:-/api/events}"
BODY="${3:-}"

JAR="$(mktemp -t flexora)"
trap 'rm -f "$JAR"' EXIT

# Field 7 of a Netscape cookie line is the value.
csrf() { awk '/XSRF-TOKEN/ {print $7}' "$JAR" | tail -1; }

curl -sS -c "$JAR" -o /dev/null "$BASE/api/auth/csrf"

STATUS="$(curl -sS -b "$JAR" -c "$JAR" -o /dev/null -w '%{http_code}' \
  -H "X-XSRF-TOKEN: $(csrf)" \
  --data-urlencode "username=$USERNAME" \
  --data-urlencode "password=$PASSWORD" \
  "$BASE/api/auth/login")"

if [ "$STATUS" != "204" ]; then
  echo "Login failed for '$USERNAME': HTTP $STATUS" >&2
  echo "Set FLEXORA_USER / FLEXORA_PASS, or check the backend is running on $BASE" >&2
  exit 1
fi

# Logging in rotates the CSRF token as part of session-fixation protection, and
# the new one only reaches the cookie jar on a subsequent request. Without this
# refresh every POST/PATCH/DELETE below would be rejected with 403.
curl -sS -b "$JAR" -c "$JAR" -o /dev/null "$BASE/api/auth/csrf"
if [ -n "$BODY" ]; then
  curl -sS -b "$JAR" -c "$JAR" -X "$METHOD" \
    -H "X-XSRF-TOKEN: $(csrf)" \
    -H 'Content-Type: application/json' \
    --data-binary "$BODY" \
    "$BASE$ENDPOINT"
else
  curl -sS -b "$JAR" -c "$JAR" -X "$METHOD" \
    -H "X-XSRF-TOKEN: $(csrf)" \
    "$BASE$ENDPOINT"
fi
echo
