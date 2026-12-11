#!/usr/bin/env bash
# Chay 6 service StudyY tu repo, dung file env trong ~/studyy/env.
#
#   bash run.sh auth            # chay 1 service o tien trinh hien tai (dung trong tmux)
#   bash run.sh start|stop|status   # chay ca 6 bang nohup (khong can tmux)
#
# Bien tuy chon:
#   REPO=<repo>            thu muc chua backend/ (mac dinh: repo chua script nay)
#   ENVDIR=<thu muc>       thu muc chua *.env (mac dinh: scripts/vps/env)
set -euo pipefail

HERE=$(cd "$(dirname "$0")" && pwd)
REPO="${REPO:-$(cd "$HERE/../.." && pwd)}"   # mac dinh: chinh repo chua script nay
ENVDIR="${ENVDIR:-$HERE/env}"               # mac dinh: scripts/vps/env
LOGDIR="${LOGDIR:-$HERE/logs}"
RUNPID="${RUNPID:-$HERE/pids}"
mkdir -p "$LOGDIR" "$RUNPID"

jar_of() {
    case "$1" in
    auth)      echo "$REPO/backend/Authentication/authentication_backend/target/demo-0.0.1-SNAPSHOT.jar" ;;
    study)     echo "$REPO/backend/Time/outside_study+summary_time/target/study_backend-0.0.1-SNAPSHOT.jar" ;;
    test)      echo "$REPO/backend/Test/test_backend/target/test_backend-0.0.1-SNAPSHOT.jar" ;;
    flashcard) echo "$REPO/backend/Flashcard/flashcard_backend/target/flashcard_backend-0.0.1-SNAPSHOT.jar" ;;
    group)     echo "$REPO/backend/Group/group_backend/target/group_backend-0.0.1-SNAPSHOT.jar" ;;
    meeting)   echo "$REPO/backend/Meeting/meeting_backend/target/meeting_backend-0.0.1-SNAPSHOT.jar" ;;
    *) return 1 ;;
    esac
}

port_of() {
    case "$1" in
    auth) echo 8081 ;; study) echo 8082 ;; test) echo 8083 ;;
    flashcard) echo 8084 ;; group) echo 8086 ;; meeting) echo 8085 ;;
    esac
}

# Thu tu: auth la cong vao, group truoc meeting (meeting goi sang group)
ORDER="auth study test flashcard group meeting"

load_env() {
    local svc=$1 env="$ENVDIR/$1.env"
    [ -f "$env" ] || { echo "thieu $env" >&2; return 1; }
    set -a; . "$env"; set +a
    # Log ghi vao home, khong ghi /opt (co the khong co quyen)
    export LOG_FILE="$LOGDIR/$svc.log"
}

run_one() {
    local svc=$1 jar extra=""
    jar=$(jar_of "$svc") || { echo "service la: $ORDER" >&2; exit 2; }
    [ -f "$jar" ] || { echo "thieu jar: $jar (chua build?)" >&2; exit 1; }
    load_env "$svc"
    # Module auth khong co application.properties trong git: nap tuy chinh rieng neu co.
    if [ "$svc" = auth ] && [ -f "$ENVDIR/auth.extra.properties" ]; then
        extra="--spring.config.additional-location=file:$ENVDIR/auth.extra.properties"
    fi
    exec java -Xmx384m -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8 \
        -jar "$jar" $extra
}

case "${1:-}" in
auth|study|test|flashcard|group|meeting)
    run_one "$1"
    ;;
start)
    for svc in $ORDER; do
        jar=$(jar_of "$svc")
        [ -f "$jar" ] || { echo "thieu jar $svc" >&2; exit 1; }
        [ -f "$ENVDIR/$svc.env" ] || { echo "thieu $ENVDIR/$svc.env" >&2; exit 1; }
        (
            set -a; . "$ENVDIR/$svc.env"; set +a
            export LOG_FILE="$LOGDIR/$svc.log"
            extra=()
            [ "$svc" = auth ] && [ -f "$ENVDIR/auth.extra.properties" ] &&
                extra=(--spring.config.additional-location="file:$ENVDIR/auth.extra.properties")
            nohup java -Xmx384m -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8 \
                -jar "$jar" "${extra[@]}" >> "$LOGDIR/$svc.out" 2>&1 &
            echo $! > "$RUNPID/$svc.pid"
        )
        echo "da chay $svc :$(port_of "$svc") pid $(cat "$RUNPID/$svc.pid")"
    done
    echo
    echo "cho khoi dong (toi da 90s)..."
    for svc in $ORDER; do
        port=$(port_of "$svc")
        ok=0
        for _ in $(seq 1 45); do
            if curl -fs "http://127.0.0.1:$port/api/v1/health" >/dev/null 2>&1; then
                echo "OK      $svc :$port"; ok=1; break
            fi
            sleep 2
        done
        [ $ok = 1 ] || echo "LOI     $svc :$port — xem $LOGDIR/$svc.out" >&2
    done
    ;;
stop)
    for svc in $ORDER; do
        if [ -f "$RUNPID/$svc.pid" ]; then
            kill "$(cat "$RUNPID/$svc.pid")" 2>/dev/null || true
            rm -f "$RUNPID/$svc.pid"
            echo "da dung $svc"
        fi
    done
    ;;
status)
    for svc in $ORDER; do
        port=$(port_of "$svc")
        printf '%-10s :%s  ' "$svc" "$port"
        curl -s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:$port/api/v1/health" || echo down
    done
    ;;
*)
    echo "Dung:"
    echo "  bash run.sh <auth|study|test|flashcard|group|meeting>   # chay 1 service (tmux)"
    echo "  bash run.sh start|stop|status                            # chay ca 6 (nohup)"
    exit 2
    ;;
esac
