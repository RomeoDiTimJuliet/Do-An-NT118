# Chạy 6 service trên VPS bằng tmux (không dùng systemd)

Hai script, hai bước. Cần: repo này (đã build) và 6 tệp `.env` lấy từ VPS.

```text
scripts/vps/
├── export-env.sh    # chạy 1 lần trên VPS: chép /opt/studyy*/.env về env/
├── run.sh           # chạy service từ jar trong repo
└── env/
    ├── .gitkeep
    ├── .gitignore   # bỏ qua *.env — KHÔNG commit bí mật
    └── auth.env  study.env  test.env  flashcard.env  group.env  meeting.env
```

`env/` chỉ chứa tệp `.env` thật trên máy, repo không bao giờ chứa chúng.
`logs/` và `pids/` được `run.sh` tạo khi chạy, cũng bị bỏ qua.

## 1. Tắt systemd (nếu đang chạy)

```bash
systemctl stop studyy-auth studyy-study studyy-test studyy-flashcard studyy-group studyy-meeting
```

Không tắt thì hai bên tranh cổng `8081`–`8086`.

## 2. Lấy `.env` từ bản cài cũ

```bash
sudo bash scripts/vps/export-env.sh
```

Kết quả: `scripts/vps/env/*.env` (chmod 600). Script in số giá trị `JWT_SECRET_BASE64` khác
nhau — **phải là 1**, không thì các service trả 401 lẫn nhau.

Không còn bản cài cũ: chép `backend/Authentication/authentication_backend/src/main/resources/application.example.properties`
làm mẫu và tự điền, hoặc dùng `backend/*/deploy/remote-setup.sh` để sinh.

## 3. Chạy

**tmux, mỗi service một cửa sổ** (log hiện trực tiếp, `Ctrl+C` để dừng):

```bash
tmux new -s studyy -n auth
```

```bash
bash scripts/vps/run.sh auth
```

Tạo cửa sổ mới bằng `Ctrl+b` `c`, lần lượt cho `study`, `test`, `flashcard`, `group`, `meeting`.
Thoát ra mà vẫn chạy: `Ctrl+b` `d`.

**Một lệnh cho cả 6, không cần tmux:**

```bash
bash scripts/vps/run.sh start      # nohup, in OK/LOI cho từng cổng
```

```bash
bash scripts/vps/run.sh status
```

```bash
bash scripts/vps/run.sh stop
```

Thứ tự khởi động: `auth` → `study` → `test` → `flashcard` → `group` → `meeting`
(auth là cổng vào, meeting gọi sang group).

## Biến tuỳ chọn

| Biến | Mặc định |
| --- | --- |
| `REPO` | thư mục repo chứa script này |
| `ENVDIR` | `scripts/vps/env` |
| `LOGDIR` | `scripts/vps/logs` |
| `RUNPID` | `scripts/vps/pids` |

Ví dụ:

```bash
REPO=/srv/Do-An-NT118 bash scripts/vps/run.sh start
```

`.env` được nạp bằng `set -a; . file; set +a`, nên biến trong tệp thắng mặc định của
`application.properties`. `run.sh` ghi đè thêm `LOG_FILE` trỏ vào `LOGDIR`,
để không phải ghi vào `/opt/studyy/logs`.

Kiểm tra nhanh xem một `.env` có nạp đúng không:

```bash
bash -c 'set -a; . scripts/vps/env/auth.env; set +a; env | grep -E "^(DB_URL|JWT_SECRET_BASE64|SERVER_PORT)="'
```

## Quay lại systemd

```bash
bash scripts/vps/run.sh stop
systemctl start studyy-auth studyy-study studyy-test studyy-flashcard studyy-group studyy-meeting
```
