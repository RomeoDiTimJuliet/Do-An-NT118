#!/usr/bin/env bash
# ==============================================================
# StudyY Auth - backup database hang ngay
#
# Cron de xuat (chay 03:00 moi ngay, giu 7 ban):
#   0 3 * * * /opt/studyy/scripts/backup.sh >> /opt/studyy/logs/backup.log 2>&1
# ==============================================================

set -euo pipefail

APP_DIR=/opt/studyy
KEEP=7
STAMP=$(date +%Y%m%d-%H%M%S)
OUT="$APP_DIR/backups/studyy_dtb-$STAMP.sql.gz"

# shellcheck disable=SC1091
set -a; . "$APP_DIR/.env"; set +a

mkdir -p "$APP_DIR/backups"

PGPASSWORD="$DB_PASSWORD" pg_dump \
    -h 127.0.0.1 \
    -U "$DB_USERNAME" \
    -d studyy_dtb \
    --no-owner \
    --clean \
    --if-exists \
    | gzip -9 > "$OUT"

chmod 600 "$OUT"
ln -sfn "$OUT" "$APP_DIR/backups/latest.sql.gz"

# Xoa ban cu
ls -1t "$APP_DIR"/backups/studyy_dtb-*.sql.gz 2>/dev/null \
    | tail -n +$((KEEP + 1)) \
    | xargs -r rm -f

echo "$(date -Is) backup ok: $(du -h "$OUT" | cut -f1) $OUT"