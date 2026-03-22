#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# Skillnex MySQL Restore Script
# Usage: ./scripts/restore.sh [S3_KEY]
# Example: ./scripts/restore.sh backups/skillnex/20261201_020000/skillnex_20261201_020000.sql.gz
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_USER="${DB_USER:-root}"
DB_PASS="${DB_PASS:-Parth123}"
DB_NAME="${DB_NAME:-skillnex}"
S3_BUCKET="${S3_BUCKET:-skillnex-backups-production}"

S3_KEY="${1:-}"

if [ -z "$S3_KEY" ]; then
  echo "Usage: $0 <s3-key>"
  echo ""
  echo "Available backups:"
  aws s3 ls "s3://${S3_BUCKET}/backups/${DB_NAME}/" --recursive \
    | sort -r | head -20 | awk '{print $4}'
  exit 1
fi

RESTORE_FILE="/tmp/restore_${DB_NAME}.sql.gz"

echo "[$(date -Iseconds)] Downloading s3://${S3_BUCKET}/${S3_KEY}..."
aws s3 cp "s3://${S3_BUCKET}/${S3_KEY}" "$RESTORE_FILE"

echo "[$(date -Iseconds)] Restoring into database '${DB_NAME}'..."

# !! WARNING – this drops and recreates the database !!
mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p"$DB_PASS" -e \
  "DROP DATABASE IF EXISTS ${DB_NAME}; CREATE DATABASE ${DB_NAME} CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

zcat "$RESTORE_FILE" | mysql \
  -h "$DB_HOST" \
  -P "$DB_PORT" \
  -u "$DB_USER" \
  -p"$DB_PASS" \
  "$DB_NAME"

rm -f "$RESTORE_FILE"
echo "[$(date -Iseconds)] ✅ Restore complete."
