#!/usr/bin/env bash
# ==============================================================
# StudyY Auth - provisioning mot lan tren VPS
#
# Chay bang root:  bash remote-setup.sh
#
# Script nay IDEMPOTENT: chay lai nhieu lan khong hong du lieu.
# No KHONG dong vao bat ky service nao dang chay san (caddy,
# asterisk, bot, ...). Chi them:
#   - user he thong studyy
#   - /opt/studyy/{app,config,db,scripts,logs,backups}
#   - role + database PostgreSQL rieng
#   - file cau hinh /opt/studyy/.env (chmod 600)
# ==============================================================

set -euo pipefail

APP_DIR=/opt/studyy
DB_NAME=${DB_NAME:-studyy_dtb}
DB_USER=${DB_USER:-studyy_app}
SCHEMA_SRC=${SCHEMA_SRC:-/opt/studyy/db/schema.sql}

log() { printf '\n\033[36m==> %s\033[0m\n' "$1"; }

if [ "$(id -u)" -ne 0 ]; then
    echo "Phai chay bang root" >&2
    exit 1
fi

log "1. Tao user he thong studyy"
if ! id studyy >/dev/null 2>&1; then
    useradd --system --no-create-home --shell /usr/sbin/nologin studyy
    echo "da tao user studyy"
else
    echo "user studyy da ton tai"
fi

log "2. Tao cay thu muc $APP_DIR"
mkdir -p "$APP_DIR"/{app,config,db,scripts,logs,backups}
chown -R studyy:studyy "$APP_DIR"
chmod 750 "$APP_DIR"
chmod 755 "$APP_DIR/app"
chmod 750 "$APP_DIR/logs" "$APP_DIR/config" "$APP_DIR/backups"
echo "ok"

log "3. Sinh secret neu chua co"
ENV_FILE="$APP_DIR/.env"
if [ ! -f "$ENV_FILE" ]; then
    JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')
    DB_PASS=$(openssl rand -hex 24)

    cat > "$ENV_FILE" <<EOF
# StudyY Auth - bien moi truong cho systemd (EnvironmentFile)
# KHONG commit file nay. Chmod 600.
SPRING_PROFILES_ACTIVE=prod
SERVER_PORT=8081
DB_URL=jdbc:postgresql://127.0.0.1:5432/${DB_NAME}
DB_USERNAME=${DB_USER}
DB_PASSWORD=${DB_PASS}
JWT_SECRET_BASE64=${JWT_SECRET}
TOTP_ISSUER=StudyY
LOG_FILE=${APP_DIR}/logs/app.log
EOF
    chmod 600 "$ENV_FILE"
    chown root:root "$ENV_FILE"
    echo "da tao $ENV_FILE (chmod 600)"
else
    echo "$ENV_FILE da ton tai - giu nguyen secret cu"
fi

# shellcheck disable=SC1090
set -a; . "$ENV_FILE"; set +a

log "4. Tao role + database PostgreSQL"
if ! su - postgres -c "psql -tAc \"SELECT 1 FROM pg_roles WHERE rolname='${DB_USER}'\"" | grep -q 1; then
    su - postgres -c "psql -v ON_ERROR_STOP=1 -c \"CREATE ROLE ${DB_USER} LOGIN PASSWORD '${DB_PASSWORD}'\""
    echo "da tao role ${DB_USER}"
else
    echo "role ${DB_USER} da ton tai"
    su - postgres -c "psql -v ON_ERROR_STOP=1 -c \"ALTER ROLE ${DB_USER} PASSWORD '${DB_PASSWORD}'\""
fi

if ! su - postgres -c "psql -tAc \"SELECT 1 FROM pg_database WHERE datname='${DB_NAME}'\"" | grep -q 1; then
    su - postgres -c "psql -v ON_ERROR_STOP=1 -c \"CREATE DATABASE ${DB_NAME} OWNER ${DB_USER} ENCODING 'UTF8' TEMPLATE template0\""
    echo "da tao database ${DB_NAME}"
else
    echo "database ${DB_NAME} da ton tai"
fi

log "5. Import schema"
if [ -f "$SCHEMA_SRC" ]; then
    PGPASSWORD="$DB_PASSWORD" psql -h 127.0.0.1 -U "$DB_USER" -d "$DB_NAME" \
        -v ON_ERROR_STOP=1 -q -f "$SCHEMA_SRC"
    echo "da import $SCHEMA_SRC"
else
    echo "KHONG tim thay $SCHEMA_SRC - bo qua (upload truoc roi chay lai)" >&2
fi

log "6. Kiem tra ket qua"
su - postgres -c "psql -d ${DB_NAME} -c '\dt'" || true
systemctl --failed --no-legend || true

log "7. Thong tin (khong in secret)"
echo "  APP_DIR   : $APP_DIR"
echo "  ENV_FILE  : $ENV_FILE"
echo "  DB        : ${DB_NAME} @ 127.0.0.1:5432 (user ${DB_USER})"
echo "  Java      : $(java -version 2>&1 | head -1)"
echo "  Postgres  : $(psql --version)"