#!/usr/bin/env bash
set -euo pipefail

# Daily PostgreSQL backup script with 14-day retention
BACKUP_DIR="${BACKUP_DIR:-/var/backups/vinfast-postgres}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
CONTAINER="${PG_CONTAINER:-vinfast-postgres}"
DB_USER="${PG_USER:-vinfast_app}"
DB_NAME="${PG_DB:-vinfast}"

mkdir -p "$BACKUP_DIR"
STAMP="$(date +%Y%m%d_%H%M%S)"
OUT_FILE="${BACKUP_DIR}/${DB_NAME}_${STAMP}.sql.gz"

docker exec "$CONTAINER" pg_dump -U "$DB_USER" -d "$DB_NAME" | gzip > "$OUT_FILE"
find "$BACKUP_DIR" -name "${DB_NAME}_*.sql.gz" -mtime +"$RETENTION_DAYS" -delete

echo "Backup saved: ${OUT_FILE}"
