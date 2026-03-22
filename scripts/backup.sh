#!/usr/bin/env bash
# ─────────────────────────────────────────────────────────────────────────────
# Skillnex MySQL Backup Script
# Schedule with cron: 0 2 * * * /opt/skillnex/scripts/backup.sh >> /var/log/skillnex/backup.log 2>&1
# ─────────────────────────────────────────────────────────────────────────────
set -euo pipefail

# ── Config ────────────────────────────────────────────────────────────────────
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_USER="${DB_USER:-root}"
DB_PASS="${DB_PASS:-Parth123}"
DB_NAME="${DB_NAME:-skillnex}"
S3_BUCKET="${S3_BUCKET:-skillnex-backups-production}"
BACKUP_DIR="/tmp/skillnex-backups"
RETENTION_DAYS=30
TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
BACKUP_FILE="${BACKUP_DIR}/${DB_NAME}_${TIMESTAMP}.sql.gz"

# ── Ensure backup dir ─────────────────────────────────────────────────────────
mkdir -p "$BACKUP_DIR"

echo "[$(date -Iseconds)] Starting MySQL backup of '${DB_NAME}'..."

# ── Dump database ─────────────────────────────────────────────────────────────
mysqldump \
  -h "$DB_HOST" \
  -P "$DB_PORT" \
  -u "$DB_USER" \
  -p"$DB_PASS" \
  --single-transaction \
  --routines \
  --triggers \
  --add-drop-table \
  "$DB_NAME" | gzip -9 > "$BACKUP_FILE"

BACKUP_SIZE=$(du -sh "$BACKUP_FILE" | cut -f1)
echo "[$(date -Iseconds)] Backup created: ${BACKUP_FILE} (${BACKUP_SIZE})"

# ── Upload to S3 ──────────────────────────────────────────────────────────────
S3_KEY="backups/${DB_NAME}/${TIMESTAMP}/${DB_NAME}_${TIMESTAMP}.sql.gz"

aws s3 cp "$BACKUP_FILE" "s3://${S3_BUCKET}/${S3_KEY}" \
  --sse AES256 \
  --only-show-errors

echo "[$(date -Iseconds)] Uploaded to s3://${S3_BUCKET}/${S3_KEY}"

# ── Cleanup local file ────────────────────────────────────────────────────────
rm -f "$BACKUP_FILE"

# ── Remove old S3 backups ─────────────────────────────────────────────────────
CUTOFF=$(date -d "-${RETENTION_DAYS} days" +%Y-%m-%dT%H:%M:%S)
aws s3api list-objects-v2 \
  --bucket "$S3_BUCKET" \
  --prefix "backups/${DB_NAME}/" \
  --query "Contents[?LastModified<'${CUTOFF}'].Key" \
  --output text | tr '\t' '\n' | while read -r OLD_KEY; do
    if [ -n "$OLD_KEY" ]; then
      aws s3 rm "s3://${S3_BUCKET}/${OLD_KEY}"
      echo "[$(date -Iseconds)] Deleted old backup: ${OLD_KEY}"
    fi
done

echo "[$(date -Iseconds)] ✅ Backup complete."
