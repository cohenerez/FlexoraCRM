#!/usr/bin/env bash
# Nightly database dump, kept for a month.
#
# Run it from cron on the host:
#   0 3 * * * /opt/flexora/scripts/backup-db.sh >> /var/log/flexora-backup.log 2>&1
#
# A dump sitting on the same disk as the database is not a backup - it only
# survives a bad migration, not a dead server. Copy BACKUP_DIR off the machine
# as well; the last line shows one way.

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKUP_DIR="${BACKUP_DIR:-$ROOT/backups}"
KEEP_DAYS="${KEEP_DAYS:-30}"
CONTAINER="${DB_CONTAINER:-flexora-db}"

ENV_FILE="$ROOT/.env.prod"
if [[ -f "$ENV_FILE" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
fi

mkdir -p "$BACKUP_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
TARGET="$BACKUP_DIR/flexora-$STAMP.sql.gz"

echo "$(date -Is) dumping to $TARGET"
docker exec "$CONTAINER" pg_dump \
  -U "${DB_USER:-postgres}" \
  -d "${DB_NAME:-flexoracrm}" \
  --no-owner --no-privileges \
  | gzip > "$TARGET"

# A dump that cannot be read back is not a backup. gzip -t is cheap and
# catches a truncated write, which is the common way this fails silently.
gzip -t "$TARGET"
echo "$(date -Is) wrote $(du -h "$TARGET" | cut -f1)"

find "$BACKUP_DIR" -name 'flexora-*.sql.gz' -mtime +"$KEEP_DAYS" -delete
echo "$(date -Is) pruned dumps older than $KEEP_DAYS days"

# Off the machine. Uncomment once a destination exists:
# rclone copy "$TARGET" remote:flexora-backups/
