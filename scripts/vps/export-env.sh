#!/usr/bin/env bash
# Chay TREN VPS, mot lan, can sudo:
#   bash export-env.sh
# Ket qua: scripts/vps/env/{auth,study,test,flashcard,group,meeting}.env (chmod 600)
#          + fcm.json, auth.extra.properties neu co
set -euo pipefail

HERE=$(cd "$(dirname "$0")" && pwd)
OUT="${ENVDIR:-$HERE/env}"
mkdir -p "$OUT"
chmod 700 "$OUT"

copy() { # $1=nguon  $2=ten-dich
    if sudo test -f "$1"; then
        sudo install -m 600 -o "$(id -u)" -g "$(id -g)" "$1" "$OUT/$2"
        echo "ok      $2  <-  $1"
    else
        echo "bo qua  $2  (khong co $1)"
    fi
}

copy /opt/studyy/.env            auth.env
copy /opt/studyy-study/.env      study.env
copy /opt/studyy-test/.env       test.env
copy /opt/studyy-flashcard/.env  flashcard.env
copy /opt/studyy-group/.env      group.env
copy /opt/studyy-meeting/.env    meeting.env
copy /opt/studyy-group/fcm-service-account.json fcm.json
copy /opt/studyy/config/application.properties  auth.extra.properties

echo
echo -n "So gia tri JWT khac nhau (dung la 1): "
grep -h '^JWT_SECRET_BASE64=' "$OUT"/*.env 2>/dev/null | sort -u | wc -l

echo
echo "Da luu vao $OUT:"
ls -l "$OUT"
