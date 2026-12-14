#!/usr/bin/env bash
# Rebuilds V1__baseline.sql from a schema that matches the code.
#
# Why this exists: the first baseline was photographed while the database
# still held the schema of an older build, so it froze sixteen tables that no
# entity maps any more - and Flyway faithfully recreates them on every new
# database. The file is the source of truth, not the database, so fixing the
# database by hand fixes nothing.
#
# The sequence is: throw the bad photograph away, let Hibernate build the
# schema from the entities that exist today, check that what it built is
# exactly what we expect, photograph that, and then prove the photograph by
# building a database from it alone.
#
# This DESTROYS the local database twice. That is the point - there is
# nothing in it but demo rows. Do not run it against anything real.
#
#   ./scripts/rebaseline.sh            what it would do
#   ./scripts/rebaseline.sh --apply    do it

set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

APPLY=false
for arg in "$@"; do
  case "$arg" in
    --apply) APPLY=true ;;
    *) echo "unknown argument: $arg" >&2; exit 2 ;;
  esac
done

MIGRATIONS=backend/src/main/resources/db/migration
DB=${DB_NAME:-flexoracrm}

# Every table an @Entity maps, plus Flyway's own log.
EXPECTED=(app_users events google_connections intake_submissions
          invitations pairings participants tasks flyway_schema_history)

say() { printf '\n\033[1m== %s\033[0m\n' "$1"; }

if ! $APPLY; then
  cat <<EOF
Dry run. With --apply this would:

  1. delete $MIGRATIONS/V*.sql
  2. bring the stack down and destroy the database volume
  3. rebuild the backend image and start it with DDL_AUTO=update and
     FLYWAY_ENABLED=false, so Hibernate creates the schema
  4. stop unless the tables are exactly:
       ${EXPECTED[*]}
  5. write a new V1__baseline.sql from that schema
  6. destroy the volume again and start normally, so the new baseline is
     the only thing that builds the database
  7. stop unless Flyway migrated and the application started

Everything in the local database is lost. Re-run with --apply.
EOF
  exit 0
fi

# --- 1 ---------------------------------------------------------------------
say "Removing the old migrations"
if compgen -G "$MIGRATIONS/V*.sql" > /dev/null; then
  for f in "$MIGRATIONS"/V*.sql; do echo "  $f"; rm -f "$f"; done
else
  echo "  none to remove"
fi

# --- 2, 3 ------------------------------------------------------------------
say "Building a schema from the entities"
docker compose down -v
docker compose build backend
DDL_AUTO=update FLYWAY_ENABLED=false docker compose up -d

printf '  waiting for the backend'
for _ in $(seq 1 60); do
  if docker compose logs backend 2>/dev/null | grep -q "Started BackendApplication"; then
    echo " - up"
    break
  fi
  if docker compose logs backend 2>/dev/null | grep -qE "APPLICATION FAILED TO START|Error starting"; then
    echo
    docker compose logs backend | tail -40
    echo "The backend did not start. Nothing has been photographed." >&2
    exit 1
  fi
  printf '.'
  sleep 2
done

if ! docker compose logs backend | grep -q "Started BackendApplication"; then
  echo
  docker compose logs backend | tail -40
  echo "Timed out waiting for the backend." >&2
  exit 1
fi

# --- 4 ---------------------------------------------------------------------
say "Checking what Hibernate built"
actual=$(docker compose exec -T database psql -U postgres -d "$DB" -tAc \
  "select table_name from information_schema.tables
   where table_schema='public' order by 1" | tr -d '\r')

want=$(printf '%s\n' "${EXPECTED[@]}" | grep -v flyway_schema_history | sort)
got=$(printf '%s\n' "$actual" | grep -v '^$' | sort)

if [[ "$want" != "$got" ]]; then
  echo "The schema is not what it should be, so it will not be photographed."
  echo
  diff <(echo "$want") <(echo "$got") | sed 's/^</  missing: /; s/^>/  unexpected: /' || true
  echo
  echo "An unexpected table usually means its @Entity is still in the code."
  echo "Run ./scripts/remove-simplecrm-leftovers.sh --apply and start again." >&2
  exit 1
fi
printf '%s\n' "$got" | sed 's/^/  /'
echo "  - exactly as expected"

# --- 5 ---------------------------------------------------------------------
say "Photographing it"
./scripts/flyway-baseline.sh

# --- 6, 7 ------------------------------------------------------------------
say "Proving the baseline on an empty database"
docker compose down -v
docker compose up -d

printf '  waiting for the backend'
for _ in $(seq 1 60); do
  if docker compose logs backend 2>/dev/null | grep -q "Started BackendApplication"; then
    echo " - up"
    break
  fi
  printf '.'
  sleep 2
done

if ! docker compose logs backend | grep -q "Started BackendApplication"; then
  echo
  docker compose logs backend | grep -A 10 -iE "Schema-validation|APPLICATION FAILED" | head -30
  echo
  echo "The application did not start from the new baseline." >&2
  echo "Under ddl-auto=validate the message above names the column that disagrees." >&2
  exit 1
fi

docker compose logs backend | grep -E "Migrating schema|Successfully applied" | sed 's/^/  /' || true
say "Done"
echo "V1__baseline.sql now describes the schema the code actually has."
echo "Commit it. Every change from here is V2, V3, and so on."
