# Triển khai backend StudyY lên VPS mới (chỉ cần repo GitHub)

Dùng khi bạn có **một VPS Ubuntu trống** và **repo GitHub** (không cần máy đã build sẵn).
Cách gọn nhất: **clone repo lên VPS, build ngay trên VPS**, rồi dùng các script có sẵn trong
`backend/*/deploy/`. Mọi lệnh dưới đây chạy **trên VPS** bằng `root`.

Tên miền trong tài liệu là `<ten-mien>`; thay bằng tên bạn dùng.

## 0. Chuẩn bị

| Yêu cầu | Kiểm tra |
| --- | --- |
| Ubuntu 22.04 / 24.04, quyền `root` | `id` |
| Bản ghi DNS `A` của `<ten-mien>` trỏ về IP VPS | `dig +short <ten-mien>` |
| Mở cổng `22`, `80`, `443` (LiveKit: `7881/tcp`, dải UDP) | bảng firewall của nhà cung cấp |

DNS phải trỏ **thẳng** (tắt proxy Cloudflare, "DNS only"), nếu không Caddy không xin được
chứng chỉ Let's Encrypt.

```bash
apt update
apt install -y openjdk-21-jdk git curl ca-certificates
apt install -y postgresql
java -version && psql --version
```

Cài Caddy để làm HTTPS:

```bash
apt install -y debian-keyring debian-archive-keyring apt-transport-https
curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/gpg.key' \
  | gpg --dearmor -o /usr/share/keyrings/caddy-stable-archive-keyring.gpg
curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt' \
  | tee /etc/apt/sources.list.d/caddy-stable.list
apt update && apt install -y caddy
```

## 1. Lấy mã nguồn

```bash
mkdir -p /srv && cd /srv
git clone https://github.com/bluek7041-code/Do-An-NT118.git
cd Do-An-NT118
git checkout main
```

Lần sau nâng cấp chỉ cần `git -C /srv/Do-An-NT118 pull`.

## 2. Database (chạy một lần)

Thứ tự quan trọng: **auth trước** vì nó tạo role `studyy_app` và database `studyy_dtb`;
các schema còn lại (`study`, `test`, `grp`) phải import **bằng role `studyy_app`** để
bảng thuộc đúng chủ.

```bash
DBPASS='<mật-khẩu-mạnh>'          # ghi lại, dùng ở mục 4
su - postgres -c "psql -v ON_ERROR_STOP=1 -c \"CREATE ROLE studyy_app LOGIN PASSWORD '$DBPASS'\""
su - postgres -c "psql -v ON_ERROR_STOP=1 -c \"CREATE DATABASE studyy_dtb OWNER studyy_app ENCODING 'UTF8' TEMPLATE template0\""
```

```bash
cd /srv/Do-An-NT118/backend
export PGPASSWORD="$DBPASS"
sql() { psql -h 127.0.0.1 -U studyy_app -d studyy_dtb -v ON_ERROR_STOP=1 -q -f "$1"; }

sql Authentication/authentication_backend/database/schema.sql
sql "Time/outside_study+summary_time/database/scheme.sql"
sql Test/test_backend/database/schema.sql
sql Group/group_backend/database/schema.sql
# Flashcard dùng chung schema "study", chỉ có migration, phải chạy sau scheme.sql của Time
sql Flashcard/flashcard_backend/database/migrate_v9_flashcards.sql
sql Flashcard/flashcard_backend/database/migrate_v10_flashcard_images.sql
sql Flashcard/flashcard_backend/database/migrate_v11_flashcards_public.sql
```

**Kết quả đúng:** có 27 bảng ở 4 schema (`public`, `study`, `test`, `grp`):

```bash
psql -h 127.0.0.1 -U studyy_app -d studyy_dtb -Atc \
 "select table_schema, count(*) from information_schema.tables
  where table_schema in ('public','study','test','grp') group by 1 order by 1"
```

## 3. Build 6 jar trên VPS

Sáu module độc lập, có Maven Wrapper nên không phải cài Maven:

```bash
cd /srv/Do-An-NT118/backend
for m in Authentication/authentication_backend Time/outside_study+summary_time \
         Test/test_backend Flashcard/flashcard_backend Meeting/meeting_backend Group/group_backend; do
  (cd "$m" && chmod +x mvnw && ./mvnw -q -DskipTests package) || echo "FAIL $m"
done
ls -lh */*/target/*.jar
```

**Kết quả đúng:** 6 jar trong `target/`. Lần đầu tải thư viện mất vài phút.

Bỏ `-DskipTests` nếu muốn chạy 431 test backend (không cần PostgreSQL, dùng H2).

## 4. Sinh bí mật dùng chung

```bash
JWT=$(openssl rand -base64 48 | tr -d '\n')
INTERNAL=$(openssl rand -hex 32)
ADMINPW=$(openssl rand -hex 16)   # mật khẩu trang /admin, ghi lại
```

`JWT_SECRET_BASE64` **phải giống hệt** ở cả 6 service, nếu không service gọi nhau sẽ 401.

## 5. Thư mục và `.env` cho từng service

Repo có `remote-setup.sh` cho **auth** và **study**; bốn service còn lại chỉ có `deploy.sh`
và `*.service`, nên tự tạo thư mục và `.env`.

| Service | APP_DIR | Cổng |
| --- | --- | --- |
| auth | `/opt/studyy` | 8081 (điểm vào duy nhất, sau Caddy) |
| study | `/opt/studyy-study` | 8082 |
| test | `/opt/studyy-test` | 8083 |
| flashcard | `/opt/studyy-flashcard` | 8084 |
| meeting | `/opt/studyy-meeting` | 8085 |
| group | `/opt/studyy-group` | 8086 |

```bash
id studyy >/dev/null 2>&1 || useradd --system --no-create-home --shell /usr/sbin/nologin studyy

make_env() {  # $1=APP_DIR  $2=PORT  $3=tên-log  $4=dòng-thêm
  dir=$1
  mkdir -p "$dir"/{app,config,logs,scripts,db}
  chown -R studyy:studyy "$dir"; chmod 750 "$dir"; chmod 755 "$dir/app"
  {
    echo "SPRING_PROFILES_ACTIVE=prod"
    echo "SERVER_PORT=$2"
    echo "DB_URL=jdbc:postgresql://127.0.0.1:5432/studyy_dtb"
    echo "DB_USERNAME=studyy_app"
    echo "DB_PASSWORD=$DBPASS"
    echo "JWT_SECRET_BASE64=$JWT"
    echo "AUTH_BASE_URL=http://127.0.0.1:8081"
    echo "AUTH_CONNECT_TIMEOUT_MS=2000"
    echo "AUTH_READ_TIMEOUT_MS=3000"
    echo "STUDYY_INTERNAL_SECRET=$INTERNAL"
    echo "INTERNAL_SECRET=$INTERNAL"
    echo "LOG_FILE=$dir/logs/$3.log"
    printf '%s\n' "$4"
  } > "$dir/.env"
  chmod 600 "$dir/.env"; chown root:root "$dir/.env"
}

make_env /opt/studyy           8081 auth      "ADMIN_USERNAME=admin
ADMIN_PASSWORD=$ADMINPW
STUDY_BASE_URL=http://127.0.0.1:8082
TEST_BASE_URL=http://127.0.0.1:8083
GOOGLE_WEB_CLIENT_ID="
make_env /opt/studyy-study     8082 study     ""
make_env /opt/studyy-test      8083 test      ""
make_env /opt/studyy-flashcard 8084 flashcard ""
make_env /opt/studyy-group     8086 group     "MEETING_BASE_URL=http://127.0.0.1:8085"
make_env /opt/studyy-meeting   8085 meeting   "LIVEKIT_URL=
LIVEKIT_API_KEY=
LIVEKIT_API_SECRET=
LIVEKIT_TOKEN_TTL_SECONDS=7200
LIVEKIT_API_URL="
```

Ba điều dễ sai (đọc từ `application*.properties`):

- `STUDYY_INTERNAL_SECRET` là bắt buộc với **Time** và **Test** (không có giá trị mặc định →
  thiếu là không khởi động được). **Meeting** và **Group** đọc tên `INTERNAL_SECRET`.
  Đặt cả hai tên, cùng một giá trị, cho mọi service như trên.
- **Meeting** bắt buộc có mặt các dòng `LIVEKIT_URL`, `LIVEKIT_API_KEY`, `LIVEKIT_API_SECRET`
  (để trống được). Thiếu dòng là Spring báo lỗi placeholder khi khởi động.
- Không commit `.env`; tệp đã đặt `chmod 600`, chủ `root`.

## 6. Cài systemd unit và script

```bash
cd /srv/Do-An-NT118/backend
install -m 644 Authentication/authentication_backend/deploy/studyy-auth.service /etc/systemd/system/
install -m 644 "Time/outside_study+summary_time/deploy/studyy-study.service" /etc/systemd/system/
install -m 644 Test/test_backend/deploy/studyy-test.service /etc/systemd/system/
install -m 644 Flashcard/flashcard_backend/deploy/studyy-flashcard.service /etc/systemd/system/
install -m 644 Meeting/meeting_backend/deploy/studyy-meeting.service /etc/systemd/system/
install -m 644 Group/group_backend/deploy/studyy-group.service /etc/systemd/system/

install -m 755 Authentication/authentication_backend/deploy/deploy.sh        /opt/studyy/scripts/deploy.sh
install -m 755 "Time/outside_study+summary_time/deploy/deploy.sh"            /opt/studyy-study/scripts/deploy.sh
install -m 755 Test/test_backend/deploy/deploy.sh                            /opt/studyy-test/scripts/deploy.sh
install -m 755 Flashcard/flashcard_backend/deploy/deploy.sh                  /opt/studyy-flashcard/scripts/deploy.sh
install -m 755 Meeting/meeting_backend/deploy/deploy.sh                      /opt/studyy-meeting/scripts/deploy.sh
install -m 755 Group/group_backend/deploy/deploy.sh                          /opt/studyy-group/scripts/deploy.sh

systemctl daemon-reload
```

## 7. Cài jar lần đầu

Thứ tự: **auth → study → test → flashcard → group → meeting** (auth là cổng vào,
meeting gọi sang group).

```bash
cd /srv/Do-An-NT118/backend
bash /opt/studyy/scripts/deploy.sh            "$(ls Authentication/authentication_backend/target/*.jar)"
bash /opt/studyy-study/scripts/deploy.sh      "$(ls Time/outside_study+summary_time/target/*.jar)"
bash /opt/studyy-test/scripts/deploy.sh       "$(ls Test/test_backend/target/*.jar)"
bash /opt/studyy-flashcard/scripts/deploy.sh  "$(ls Flashcard/flashcard_backend/target/*.jar)"
bash /opt/studyy-group/scripts/deploy.sh      "$(ls Group/group_backend/target/*.jar)"
bash /opt/studyy-meeting/scripts/deploy.sh    "$(ls Meeting/meeting_backend/target/*.jar)"

systemctl enable studyy-auth studyy-study studyy-test studyy-flashcard studyy-group studyy-meeting
```

Mỗi lần chạy, script tự: sao lưu jar cũ → cài jar mới (giữ 3 bản) → restart → chờ health
check tối đa 90 giây → **tự rollback** nếu không lên.

Kiểm tra nội bộ:

```bash
for p in 8081 8082 8083 8084 8085 8086; do printf '%s ' $p; \
  curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:$p/api/v1/health; done
```

## 8. HTTPS bằng Caddy

Chép khối site trong `backend/Authentication/authentication_backend/deploy/Caddyfile.studxy-api.conf`
vào `/etc/caddy/Caddyfile`, **đổi tên miền** (tệp mẫu đang ghi một tên miền và IP cũ) rồi:

```bash
caddy validate --config /etc/caddy/Caddyfile
systemctl reload caddy
journalctl -u caddy -f     # chờ dòng "certificate obtained"
```

Caddy trỏ mọi request vào `127.0.0.1:8081`; năm service còn lại chỉ nghe loopback, không lộ ra
internet. Kiểm tra từ máy khác:

```bash
curl -s https://<ten-mien>/api/v1/health                      # {"status":"UP",...}
curl -s -o /dev/null -w '%{http_code}\n' https://<ten-mien>/api/v1/tests   # 401, không phải 404
```

Trang quản trị: `https://<ten-mien>/admin/` — đăng nhập `admin` / `$ADMINPW`.

## 9. Tuỳ chọn

**LiveKit (họp trực tuyến).** Cài LiveKit server; `livekit.yaml` khai báo `keys: { <API_KEY>: <secret >= 32 ký tự> }`;
mở `7881/tcp` và dải UDP. Đặt vào `/opt/studyy-meeting/.env`:
`LIVEKIT_URL=wss://livekit.<ten-mien>`, `LIVEKIT_API_KEY=...`, `LIVEKIT_API_SECRET=...`,
`LIVEKIT_API_URL=http://127.0.0.1:7880`, rồi `systemctl restart studyy-meeting`.
Không có LiveKit thì service vẫn lên nhưng chức năng họp trả lỗi.

**Thông báo đẩy (FCM).** Đặt service-account JSON ngoài repo
(`/opt/studyy-group/fcm-service-account.json`), thêm `FCM_CREDENTIALS_FILE=<đường dẫn>` vào
`/opt/studyy-group/.env`, `systemctl restart studyy-group`. Không có thì app vẫn chạy, chỉ mất push.

**Google Sign-In.** Thêm `GOOGLE_WEB_CLIENT_ID=<web client id>` vào `/opt/studyy/.env`,
restart `studyy-auth`. Thiếu thì `/auth/oauth/google` trả 503, các luồng đăng nhập khác vẫn chạy.

**Passkey.** Cần `PASSKEY_RP_ID=<ten-mien>` và `/.well-known/assetlinks.json` phục vụ qua Caddy.

**Sao lưu database hằng ngày:**

```bash
install -m 755 backend/Authentication/authentication_backend/deploy/backup.sh /opt/studyy/scripts/
echo '0 3 * * * /opt/studyy/scripts/backup.sh >> /opt/studyy/logs/backup.log 2>&1' > /etc/cron.d/studyy-auth
```

## 10. Nâng cấp về sau

```bash
cd /srv/Do-An-NT118 && git pull
cd backend/Authentication/authentication_backend && ./mvnw -q -DskipTests package
bash /opt/studyy/scripts/deploy.sh target/*.jar
```

Lặp lại cho service đã sửa. Log: `journalctl -u studyy-auth -f` hoặc `tail -f /opt/studyy/logs/app.log`.

## Lỗi thường gặp

| Triệu chứng | Nguyên nhân / cách sửa |
| --- | --- |
| `status=203/EXEC` | Sai đường dẫn jar hoặc `current.jar` chưa có; chạy lại `deploy.sh` với jar đúng. |
| 401 khi service gọi nhau | `JWT_SECRET_BASE64` khác nhau giữa các `.env`. |
| Không khởi động, báo placeholder | Thiếu biến bắt buộc — thường là `STUDYY_INTERNAL_SECRET` (Time/Test) hoặc `LIVEKIT_*` (Meeting). |
| Caddy không xin được chứng chỉ | DNS chưa trỏ về VPS, hoặc Cloudflare đang bật proxy. |
| Bảng thuộc `postgres` thay vì `studyy_app` | Mục 2 chạy `psql` bằng `postgres` thay vì `studyy_app`. |
| Health check fail rồi rollback | `journalctl -u <unit> -n 40`; thường do sai `DB_PASSWORD` hoặc thiếu biến trong `.env`. |

> Ghi chú: GitHub Actions (`maven.yml`) chỉ chạy test, **không tự deploy**. Muốn tự động
> phải tự thêm bước SSH vào workflow.
