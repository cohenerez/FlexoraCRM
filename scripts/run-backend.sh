
#!/usr/bin/env bash
# Starts the backend with the local secrets loaded from a file, so nothing
# depends on environment variables surviving in your shell.
#
# First time:
#   cp backend/.env.local.example backend/.env.local
#   then fill in GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET / APP_TOKEN_KEY
#
# Every time after that:
#   ./scripts/run-backend.sh
 
set -euo pipefail
 
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="$ROOT/backend/.env.local"
 
if [[ -f "$ENV_FILE" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
  echo "loaded $ENV_FILE"
else
  echo "no $ENV_FILE found - starting without Google credentials"
  echo "copy backend/.env.local.example to backend/.env.local to enable Google"
fi
 
if [[ -z "${APP_TOKEN_KEY:-}" ]]; then
  echo
  echo "WARNING: APP_TOKEN_KEY is empty."
  echo "The app will invent a throw-away key, and every Google token already"
  echo "stored in the database becomes unreadable after each restart."
  echo
fi
 
# Pick a launcher. The maven wrapper in this repo lives under backend/, not at
# the root, so the root ./mvnw cannot find its own properties file. Prefer a
# wrapper only where its properties are actually present; otherwise fall back
# to the maven on PATH. Override with MVN=/path/to/mvn if you need to.
pick_maven() {
  if [[ -n "${MVN:-}" ]]; then
    echo "$MVN"
  elif [[ -x "$ROOT/mvnw" && -f "$ROOT/.mvn/wrapper/maven-wrapper.properties" ]]; then
    echo "$ROOT/mvnw"
  elif command -v mvn >/dev/null 2>&1; then
    echo "mvn"
  else
    echo ""
  fi
}
 
MAVEN="$(pick_maven)"
if [[ -z "$MAVEN" ]]; then
  echo "No maven found. Install it (brew install maven) or set MVN=/path/to/mvn." >&2
  exit 1
fi
 
echo "using $MAVEN"
cd "$ROOT"
# -pl backend without -am on purpose: -am drags the parent pom into the
# reactor and spring-boot:run then cannot find a main class.
exec "$MAVEN" -pl backend spring-boot:run