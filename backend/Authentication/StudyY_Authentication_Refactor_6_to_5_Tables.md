# StudyY Authentication Backend Refactor Handoff
## Refactor database từ 6 bảng xuống 5 bảng

## 1. Mục tiêu

Authentication backend hiện tại đang sử dụng 6 bảng:

1. `users`
2. `auth_sessions`
3. `refresh_tokens`
4. `recovery_codes`
5. `admin_audit_log`
6. `passkey_credentials`

Mục tiêu refactor là giảm còn 5 bảng bằng cách:

- Xóa bảng `refresh_tokens`.
- Chuyển thông tin Refresh Token cần thiết vào `auth_sessions`.
- Giữ Access Token dưới dạng JWT stateless, không lưu trong database.
- Giữ nguyên các chức năng Authentication hiện có càng nhiều càng tốt.
- Không redesign các phần khác của Authentication trong task này.

Thiết kế mới:

1. `users`
2. `auth_sessions`
3. `recovery_codes`
4. `admin_audit_log`
5. `passkey_credentials`

---

## 2. Phạm vi thay đổi

Task này chỉ tập trung vào:

```text
auth_sessions + refresh_tokens
            ↓
       auth_sessions
```

Không tự ý redesign:

- Google authentication
- TOTP
- Recovery codes
- Passkey/WebAuthn
- Admin
- User profile
- Password flow
- Các Study service khác

Không được tiếp tục sử dụng bảng `refresh_tokens` sau khi refactor hoàn tất.

---

## 3. Thiết kế database cũ

Quan hệ hiện tại:

```text
users
  │
  │ 1:N
  ▼
auth_sessions
  │
  │ 1:N
  ▼
refresh_tokens
```

### `auth_sessions` cũ

```text
id
user_id
created_at
expires_at
revoked_at
```

### `refresh_tokens` cũ

```text
id
session_id
token_hash
created_at
expires_at
revoked_at
```

Một session có thể giữ nhiều refresh token do hệ thống đang lưu lịch sử Refresh Token Rotation.

Ví dụ:

```text
Session 51
├── RT1 - revoked
├── RT2 - revoked
└── RT3 - active
```

Thiết kế này hợp lệ nhưng phức tạp hơn mức cần thiết đối với phạm vi StudyY.

---

## 4. Thiết kế database mới

Quan hệ mới:

```text
users
  │
  │ 1:N
  ▼
auth_sessions
```

Không còn bảng `refresh_tokens`.

Mỗi `auth_sessions` chứa Refresh Token hiện tại của session đó.

Cấu trúc:

```sql
CREATE TABLE auth_sessions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    refresh_token_hash VARCHAR(64) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_auth_sessions_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_auth_session_expiry
        CHECK (expires_at > created_at)
);
```

Index:

```sql
CREATE INDEX idx_auth_sessions_user
    ON auth_sessions (user_id);

CREATE INDEX idx_auth_sessions_active
    ON auth_sessions (user_id, expires_at)
    WHERE revoked_at IS NULL;
```

---

## 5. Ý nghĩa mới của `auth_sessions`

Một record trong `auth_sessions` đại diện cho một phiên đăng nhập liên tục của một user trên một client/device.

Ví dụ:

```text
User 8

├── Session 51 - Android
└── Session 72 - Laptop
```

Một session còn active khi:

```text
revoked_at IS NULL
AND
expires_at > CURRENT_TIMESTAMP
```

Session kết thúc khi:

1. User logout.
2. Session hết `expires_at`.
3. Admin/backend chủ động revoke session.

Access Token hết hạn không đồng nghĩa session kết thúc.

---

## 6. Access Token

Access Token của StudyY là JWT stateless và không được lưu trong database.

Không tạo các cột:

```text
access_token
access_token_hash
```

trong database.

Task refactor này không thay đổi cơ chế Access Token ngoài việc đảm bảo session vẫn có thể được tham chiếu thông qua `sessionId` nếu backend hiện tại đang sử dụng.

---

## 7. Refresh Token trong thiết kế mới

Client giữ Refresh Token gốc.

Database chỉ giữ:

```text
SHA-256(refreshToken)
```

trong:

```text
auth_sessions.refresh_token_hash
```

Không lưu Refresh Token plaintext trong database.

Ví dụ:

```text
Client:
RT1 = random-secret-value

Database:
refresh_token_hash = SHA256(RT1)
```

---

## 8. Login flow mới

Khi login thành công:

```text
User login
   ↓
Verify credential
   ↓
Generate Refresh Token RT1
   ↓
Hash RT1
   ↓
Create auth_session
   ↓
Return response cho client
```

Pseudo flow:

```java
String refreshToken = refreshTokenService.generateRefreshToken();

String refreshHash =
        refreshTokenService.hashRefreshToken(refreshToken);

AuthSession session = new AuthSession();

session.setUser(user);
session.setRefreshTokenHash(refreshHash);
session.setExpiresAt(now.plusDays(7));

AuthSession savedSession =
        authSessionRepository.save(session);
```

Response contract hiện tại nên được giữ nguyên nếu có thể.

---

## 9. Refresh flow mới

Khi cần refresh:

```text
RT1
 ↓
SHA-256(RT1)
 ↓
find auth_session by refresh_token_hash
 ↓
check revoked_at
 ↓
check expires_at
 ↓
check user lock
 ↓
generate RT mới nếu dùng rotation
 ↓
update refresh_token_hash trên cùng session
```

StudyY tiếp tục sử dụng Refresh Token Rotation.

Sau khi refresh thành công:

```text
RT1
 ↓
generate RT2
 ↓
auth_sessions.refresh_token_hash = SHA256(RT2)
```

RT1 tự động trở nên không hợp lệ vì database không còn giữ hash của RT1.

Không cần lưu lịch sử:

```text
RT1
RT2
RT3
...
```

---

## 10. Refresh Token Rotation sau refactor

Thiết kế cũ:

```text
Session 51
├── RT1 revoked
├── RT2 revoked
└── RT3 active
```

Thiết kế mới:

```text
Session 51
└── refresh_token_hash = hash(RT3)
```

Khi refresh:

```text
hash(RT3)
        ↓
replaced by
        ↓
hash(RT4)
```

### Ưu điểm

- Không cần bảng `refresh_tokens`.
- Vẫn có token rotation.
- Refresh Token cũ không dùng lại được.
- Code và ERD đơn giản hơn.

### Nhược điểm

- Không còn lịch sử từng Refresh Token.
- Không thể reconstruct toàn bộ token chain từ database.
- Không triển khai reuse detection nâng cao dựa trên lịch sử token cũ.

Đối với phạm vi StudyY, trade-off này được chấp nhận.

---

## 11. Logout flow mới

Thiết kế cũ:

```text
find RefreshToken
 ↓
revoke token
 ↓
revoke session
```

Thiết kế mới:

```text
hash RT
 ↓
find AuthSession
 ↓
session.revokedAt = now
```

Pseudo:

```java
AuthSession session =
        authSessionRepository
                .findByRefreshTokenHash(hash)
                .orElseThrow(...);

session.setRevokedAt(now);

authSessionRepository.save(session);
```

Sau logout:

```text
revoked_at != NULL
```

thì Refresh Token của session đó không còn hợp lệ.

---

## 12. Entity cần thay đổi

### Xóa entity

Xóa:

```text
RefreshToken.java
```

Không để lại entity JPA ánh xạ tới `refresh_tokens`.

### Sửa `AuthSession.java`

Thêm:

```java
@Column(
    name = "refresh_token_hash",
    nullable = false,
    unique = true,
    length = 64
)
private String refreshTokenHash;
```

Cần getter/setter tương ứng.

Entity sau refactor về logic gồm:

```text
AuthSession

id
user
refreshTokenHash
createdAt
expiresAt
revokedAt
```

---

## 13. Repository cần thay đổi

### Xóa

```text
RefreshTokenRepository.java
```

### Sửa `AuthSessionRepository`

Cần hỗ trợ tìm session bằng hash của Refresh Token.

Ví dụ:

```java
Optional<AuthSession> findByRefreshTokenHash(
        String refreshTokenHash
);
```

Nên giữ các query hiện tại phục vụ:

- kiểm tra session active;
- revoke tất cả session của user;
- đếm session active;
- admin session management.

Không còn query nào được phép phụ thuộc `RefreshToken` entity.

---

## 14. Service cần thay đổi

Các service cần review:

```text
AuthService
RefreshTokenService
AdminUserService
UserService
PasswordService
GoogleAuthService
PasskeyService
```

Tập trung đặc biệt vào `AuthService`.

### `RefreshTokenService`

Service này vẫn được giữ.

Nó vẫn chịu trách nhiệm:

```text
generateRefreshToken()
hashRefreshToken()
```

Chỉ thay đổi nơi hash được lưu:

```text
OLD:
refresh_tokens.token_hash

NEW:
auth_sessions.refresh_token_hash
```

Không xóa `RefreshTokenService` chỉ vì xóa bảng `refresh_tokens`.

---

## 15. `AuthService.createSession()` cần refactor

Thiết kế cũ:

```text
Create AuthSession
        ↓
Create RefreshToken entity
        ↓
Save RefreshToken
```

Thiết kế mới:

```text
Generate RT
        ↓
Create AuthSession containing RT hash
        ↓
Save AuthSession
```

Không tạo `RefreshToken` entity.

---

## 16. `AuthService.refresh()` cần refactor

Thiết kế cũ:

```text
hash RT
 ↓
RefreshTokenRepository.findByTokenHash()
 ↓
get AuthSession through RefreshToken
 ↓
revoke old RefreshToken
 ↓
create new RefreshToken row
```

Thiết kế mới:

```text
hash RT
 ↓
AuthSessionRepository.findByRefreshTokenHash()
 ↓
validate session
 ↓
generate RT mới
 ↓
replace session.refreshTokenHash
```

Không INSERT thêm row khi refresh.

Chỉ UPDATE session hiện tại.

---

## 17. `AuthService.logout()` cần refactor

Thiết kế cũ:

```text
find RefreshToken
 ↓
revoke token
 ↓
revoke session
```

Thiết kế mới:

```text
hash RT
 ↓
find AuthSession
 ↓
session.revokedAt = now
```

Một session bị revoke đồng nghĩa Refresh Token của session đó không còn hợp lệ.

---

## 18. Admin revoke session

Các chức năng kiểu:

```text
revoke all user sessions
lock user
delete user
```

phải tiếp tục hoạt động.

`AuthSessionRepository.revokeAllActiveSessionsForUser(...)` có thể tiếp tục được dùng.

Không còn bước revoke/delete các record trong `refresh_tokens`.

---

## 19. Delete account

Vì:

```sql
auth_sessions.user_id
REFERENCES users(id)
ON DELETE CASCADE
```

khi xóa user:

```text
users row
 ↓
auth_sessions tự động bị xóa
```

Không còn cascade tiếp tới `refresh_tokens`.

---

## 20. Database schema mới

Database Authentication sau refactor gồm đúng 5 bảng:

```text
users
auth_sessions
recovery_codes
admin_audit_log
passkey_credentials
```

Quan hệ:

```text
                         users
                           │
             ┌─────────────┼─────────────┐
             │             │             │
             ▼             ▼             ▼
       auth_sessions recovery_codes passkey_credentials


admin_audit_log
    │
    └── target_user_id
        không FK tới users
```

Không còn:

```text
refresh_tokens
otp_challenges
password_reset_tokens
```

---

## 21. SQL chuẩn của `auth_sessions`

Agent phải sử dụng cấu trúc logic tương đương:

```sql
CREATE TABLE auth_sessions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    refresh_token_hash VARCHAR(64) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_auth_sessions_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_auth_session_expiry
        CHECK (expires_at > created_at)
);

CREATE INDEX idx_auth_sessions_user
    ON auth_sessions (user_id);

CREATE INDEX idx_auth_sessions_active
    ON auth_sessions (user_id, expires_at)
    WHERE revoked_at IS NULL;
```

---

## 22. Những file dự kiến phải sửa/xóa

Backend path:

```text
backend/Authentication/authentication_backend/
```

### Database

Sửa consolidated schema để:

```text
DELETE refresh_tokens table definition
ADD refresh_token_hash vào auth_sessions
```

### Entity

```text
MODIFY:
src/main/java/com/example/demo/entity/AuthSession.java

DELETE:
src/main/java/com/example/demo/entity/RefreshToken.java
```

### Repository

```text
MODIFY:
src/main/java/com/example/demo/repository/AuthSessionRepository.java

DELETE:
src/main/java/com/example/demo/repository/RefreshTokenRepository.java
```

### Service

Ít nhất review và sửa:

```text
src/main/java/com/example/demo/service/AuthService.java
src/main/java/com/example/demo/service/RefreshTokenService.java
```

`RefreshTokenService` không nhất thiết xóa.

### Tests

Tìm toàn bộ test đang mock/import:

```text
RefreshToken
RefreshTokenRepository
```

và chuyển chúng sang `AuthSession`.

---

## 23. Search toàn project trước khi hoàn thành

Agent cần tìm toàn bộ reference tới:

```text
RefreshToken
RefreshTokenRepository
refresh_tokens
tokenHash
getSession()
setSession()
```

Có thể dùng:

```bash
git grep "RefreshToken"
git grep "RefreshTokenRepository"
git grep "refresh_tokens"
```

Sau refactor, `RefreshToken` vẫn có thể xuất hiện trong tên:

```text
RefreshTokenService
InvalidRefreshTokenException
refreshToken field của DTO
```

Điều này bình thường.

Chỉ những reference tới:

```text
RefreshToken ENTITY
RefreshTokenRepository
refresh_tokens TABLE
```

mới phải biến mất.

---

## 24. API contract

Không nên thay đổi API contract nếu không cần thiết.

Client vẫn nhận cấu trúc response hiện tại.

Refresh request vẫn gửi Refresh Token như trước.

Logout request vẫn có thể gửi Refresh Token như trước.

Mục tiêu là thay đổi persistence model phía backend mà hạn chế làm Android client bị ảnh hưởng.

---

## 25. Security requirements phải giữ

### Access Token

- JWT stateless.
- Không lưu DB.

### Refresh Token

- Sinh random đủ mạnh.
- Client giữ token plaintext.
- Database chỉ lưu SHA-256 hash.
- Không log Refresh Token.
- Không trả hash cho client.
- Rotation sau mỗi refresh.
- Session revoked thì Refresh Token vô hiệu.

---

## 26. Test cases bắt buộc sau refactor

### Login

```text
Login thành công
→ tạo đúng 1 auth_session
→ refresh_token_hash có giá trị
→ trả response hợp lệ cho client
```

### Refresh

```text
RT hợp lệ
→ refresh thành công
→ trả RT mới nếu dùng rotation
→ auth_sessions.refresh_token_hash thay đổi
```

### Old Refresh Token

```text
RT1 đã rotate
→ dùng lại RT1
→ bị reject
```

### Logout

```text
logout bằng RT hiện tại
→ session.revoked_at != null
→ RT không dùng refresh được nữa
```

### Expired session

```text
expires_at <= now
→ refresh bị reject
```

### Locked user

```text
session còn hạn
nhưng user bị lock
→ refresh bị reject
```

### Multi-device

```text
User login Android
→ Session A

User login Laptop
→ Session B

Logout Android
→ Session A revoked
→ Session B vẫn active
```

---

## 27. Ưu điểm của thiết kế mới

### Database đơn giản hơn

Từ:

```text
users
 ↓
auth_sessions
 ↓
refresh_tokens
```

thành:

```text
users
 ↓
auth_sessions
```

### Ít abstraction hơn

Bỏ:

```text
RefreshToken entity
RefreshTokenRepository
refresh_tokens table
```

### Dễ giải thích

Một `auth_sessions` đại diện cho:

> Một lần đăng nhập liên tục và Refresh Token hiện tại của lần đăng nhập đó.

### Vẫn hỗ trợ

- JWT Access Token.
- Refresh Token.
- Refresh Token Rotation.
- Logout.
- Revoke session.
- Multiple devices.
- Session expiration.
- Account lock.

---

## 28. Nhược điểm chấp nhận

Thiết kế mới không giữ lịch sử tất cả Refresh Token.

Không còn:

```text
RT1 revoked
RT2 revoked
RT3 active
```

mà chỉ còn:

```text
current refresh token hash
```

Do đó:

- Không có token history.
- Khó triển khai Refresh Token Reuse Detection nâng cao.
- Không audit được từng lần rotate chỉ từ database.

Đối với scope StudyY hiện tại, những khả năng này không cần thiết và đổi lại database/backend đơn giản hơn đáng kể.

---

## 29. Definition of Done

Refactor được coi là hoàn thành khi:

1. Authentication DB còn đúng 5 bảng:
   - `users`
   - `auth_sessions`
   - `recovery_codes`
   - `admin_audit_log`
   - `passkey_credentials`

2. Không còn table:
   - `refresh_tokens`

3. Không còn:
   - `RefreshToken` JPA entity
   - `RefreshTokenRepository`

4. `AuthSession` có:
   - `refreshTokenHash`

5. Login tạo session và lưu hash của RT trực tiếp vào session.

6. Refresh tìm session bằng hash của RT.

7. Refresh rotation UPDATE hash trên cùng session.

8. Logout revoke session.

9. Access Token vẫn là JWT stateless và không được lưu DB.

10. Multi-device login vẫn hoạt động.

11. Existing API contract với Android không bị thay đổi ngoài trường hợp thật sự cần thiết.

12. Các test Authentication liên quan login/refresh/logout đều pass.

13. Project compile và chạy test thành công.

---

## 30. Tóm tắt quyết định kiến trúc

Trước:

```text
User
  ↓
AuthSession
  ↓
RefreshToken
```

Sau:

```text
User
  ↓
AuthSession
      └── refreshTokenHash
```

Access Token:

```text
JWT stateless
→ không lưu database
```

Refresh Token:

```text
plaintext nằm ở client

SHA-256 hash nằm ở:
auth_sessions.refresh_token_hash
```

Đây là refactor nhằm đơn giản hóa Authentication backend mà vẫn giữ nguyên các chức năng session/token chính cần thiết cho StudyY.
