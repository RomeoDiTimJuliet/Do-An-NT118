#!/usr/bin/env bash
# ==============================================================
# StudyY Auth - nang cap v7 -> v8 tren VPS (THAO TAC PHA HUY)
#
# Chay bang root tren VPS:
#   bash /opt/studyy/scripts/upgrade-v8.sh
#
# Script nay:
#   1. backup database (bat buoc thanh cong)
#   2. dung service
#   3. chay migration v8 (xoa auth_sessions + refresh_tokens)
#   4. start lai service
#   5. kiem tra health
#
# KHONG tu rollback du lieu: bang refresh_tokens da bi xoa vinh vien.
# Muon quay lui phai restore tu file backup o buoc 1.
# ==============================================================

set -euo pipefail

APP_DIR=/opt/studyy
UNIT=studyy-auth
HEALTH_URL=http://127.0.0.1:8081/api/v1/health
SCHEMA_SRC="$APP_DIR/db/schema.sql"
MIGRATE_SRC="$APP_DIR/db/migrate_v8_refresh_tokens_into_sessions.sql"
BACKUP_DIR="$APP_DIR/backups"
STAMP=$(date +%Y%m%d-%H%M%S)
BACKUP_FILE="$BACKUP_DIR/pre-v8-$STAMP.dump"

log() { printf '\n\033[36m==> %s\033[0m\n' "$1"; }
die() { printf '\n\033[31mLOI: %s\033[0m\n' "$1" >&2; exit 1; }

if [ "$(id -u)" -ne 0 ]; then
    die "Phai chay bang root"
fi

[ -f "$MIGRATE_SRC" ] || die "Khong tim thay $MIGRATE_SRC"
[ -f "$APP_DIR/.env" ] || die "Khong tim thay $APP_DIR/.env"

# shellcheck disable=SC1091
set -a; . "$APP_DIR/.env"; set +a

DB_NAME="${DB_NAME:-studyy_dtb}"
DB_USER="${DB_USER:-studyy_app}"

export PGPASSWORD="$DB_PASSWORD"

log "0. Trang thai database hien tai"
psql -h 127.0.0.1 -U "$DB_USER" -d "$DB_NAME" -v ON_ERROR_STOP=1 -q <<'SQL'
SELECT
    to_regclass(current_schema() || '.auth_sessions')  AS auth_sessions,
    to_regclass(current_schema() || '.refresh_tokens') AS refresh_tokens,
    (SELECT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'auth_sessions'
          AND column_name = 'refresh_token_hash'
    )) AS has_refresh_token_hash,
    (SELECT COUNT(*) FROM users)                       AS users,
    (SELECT COUNT(*) FROM auth_sessions)               AS sessions;
SQL

log "1. Backup database -> $BACKUP_FILE"
install -d -o studyy -g studyy -m 750 "$BACKUP_DIR"
pg_dump -h 127.0.0.1 -U "$DB_USER" -d "$DB_NAME" \
    --format=custom --no-owner --no-privileges \
    -f "$BACKUP_FILE"

[ -s "$BACKUP_FILE" ] || die "File backup rong - dung lai, chua thay doi gi"
chown studyy:studyy "$BACKUP_FILE"
echo "backup ok: $(stat -c%s "$BACKUP_FILE") bytes"

log "2. Dung service"
systemctl stop "$UNIT" 2>/dev/null || true
systemctl is-active --quiet "$UNIT" && die "Service van dang chay - dung lai"
echo "service stopped"

log "3. Chay migration v8"
psql -h 127.0.0.1 -U "$DB_USER" -d "$DB_NAME" \
    -v ON_ERROR_STOP=1 -q -f "$MIGRATE_SRC"
echo "migration ok"

log "4. Dong bo schema con lai (idempotent)"
psql -h 127.0.0.1 -U "$DB_USER" -d "$DB_NAME" \
    -v ON_ERROR_STOP=1 -q -f "$SCHEMA_SRC"
echo "schema ok"

log "5. Kiem tra schema sau migration"
psql -h 127.0.0.1 -U "$DB_USER" -d "$DB_NAME" -v ON_ERROR_STOP=1 -q <<'SQL'
SELECT
    to_regclass(current_schema() || '.refresh_tokens') AS refresh_tokens_should_be_null,
    (SELECT is_nullable FROM information_schema.columns
     WHERE table_schema = current_schema()
       AND table_name = 'auth_sessions'
       AND column_name = 'refresh_token_hash')       AS refresh_token_hash_nullable,
    (SELECT COUNT(*) FROM auth_sessions)             AS sessions;
SQL

log "6. Start service"
systemctl start "$UNIT"

log "7. Health check (toi da 90s)"
HEALTHY=0
for i in $(seq 1 30); do
    CODE=$(curl -s -o /dev/null -w '%{http_code}' "$HEALTH_URL" || true)
    if [ "$CODE" = "200" ]; then
        HEALTHY=1
        echo "OK sau ${i}x3s (HTTP $CODE)"
        break
    fi
    sleep 3
done

if [ "$HEALTHY" -ne 1 ]; then
    echo "Health check THAT BAI" >&2
    journalctl -u "$UNIT" -n 60 --no-pager >&2 || true
    echo
    echo "KHONG tu rollback du lieu. Backup: $BACKUP_FILE" >&2
    echo "Restore:" >&2
    echo "  systemctl stop $UNIT" >&2
    echo "  dropdb -h 127.0.0.1 -U $DB_USER $DB_NAME && createdb -h 127.0.0.1 -U $DB_USER -O $DB_USER $DB_NAME" >&2
    echo "  pg_restore -h 127.0.0.1 -U $DB_USER -d $DB_NAME --no-owner $BACKUP_FILE" >&2
    exit 1
fi

log "8. Xong"
echo "  Backup : $BACKUP_FILE"
echo "  Log    : journalctl -u $UNIT -f"
