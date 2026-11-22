-- =====================================================================
-- StudyY Authentication Database
-- CONSOLIDATED SCHEMA - SIMPLIFIED SESSION DESIGN
--
-- PostgreSQL 16+
--
-- Fresh database schema.
--
-- Refresh Token được lưu trực tiếp trong auth_sessions dưới dạng SHA-256 hash.
-- Access Token là JWT stateless, KHÔNG lưu trong database.
--
-- Tables:
--   1. users
--   2. auth_sessions
--   3. recovery_codes
--   4. admin_audit_log
--   5. passkey_credentials
-- =====================================================================


-- =====================================================================
-- 1. USERS
-- =====================================================================

CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    -- Login identities
    phone_number VARCHAR(20) UNIQUE,

    google_sub VARCHAR(255),

    email VARCHAR(255),

    avatar_url VARCHAR(512),

    -- NULL nếu tài khoản Google chưa đặt password
    password_hash VARCHAR(255),

    -- Profile
    first_name VARCHAR(100) NOT NULL,

    last_name VARCHAR(100) NOT NULL,

    -- Verification
    phone_verified BOOLEAN NOT NULL DEFAULT FALSE,

    -- TOTP
    totp_secret VARCHAR(64),

    totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,

    totp_confirmed_at TIMESTAMPTZ,

    totp_last_used_step BIGINT,

    totp_failed_attempts INT NOT NULL DEFAULT 0,

    totp_locked_until TIMESTAMPTZ,

    -- Admin lock
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,

    locked_at TIMESTAMPTZ,

    locked_reason VARCHAR(255),

    -- Metadata
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_user_totp_state
        CHECK (
            totp_enabled = FALSE
                OR totp_confirmed_at IS NOT NULL
            ),

    CONSTRAINT chk_user_totp_attempts
        CHECK (
            totp_failed_attempts >= 0
                AND totp_failed_attempts <= 5
            ),

    CONSTRAINT chk_user_has_identity
        CHECK (
            phone_number IS NOT NULL
                OR google_sub IS NOT NULL
            )
);


CREATE UNIQUE INDEX uq_users_google_sub
    ON users (google_sub)
    WHERE google_sub IS NOT NULL;


CREATE UNIQUE INDEX uq_users_email_lower
    ON users (LOWER(email))
    WHERE email IS NOT NULL;


CREATE INDEX idx_users_created_at
    ON users (created_at DESC);


CREATE INDEX idx_users_locked
    ON users (is_locked)
    WHERE is_locked = TRUE;



-- =====================================================================
-- 2. AUTH SESSIONS
-- =====================================================================
--
-- Một record = một phiên đăng nhập.
--
-- Access Token:
--   - JWT
--   - KHÔNG lưu database.
--
-- Refresh Token:
--   - Client giữ token gốc.
--   - Server chỉ lưu SHA-256 hash trong bảng này.
--
-- Khi refresh:
--   - refresh token cũ bị thay thế bằng token mới.
--   - refresh_token_hash được UPDATE.
-- =====================================================================

CREATE TABLE auth_sessions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    -- SHA-256 hex = 64 ký tự.
    -- Không lưu refresh token gốc.
    refresh_token_hash VARCHAR(64) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Thời điểm session / refresh token hết hạn.
    expires_at TIMESTAMPTZ NOT NULL,

    -- NULL = session còn hoạt động.
    -- Có giá trị = logout / revoke.
    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_auth_sessions_user
    FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE,

    CONSTRAINT chk_auth_session_expiry
    CHECK (
    expires_at > created_at
                                       )
);


CREATE INDEX idx_auth_sessions_user
    ON auth_sessions (user_id);


CREATE INDEX idx_auth_sessions_active
    ON auth_sessions (user_id, expires_at)
    WHERE revoked_at IS NULL;



-- =====================================================================
-- 3. RECOVERY CODES
-- =====================================================================
--
-- Recovery Code dùng khi người dùng mất quyền truy cập TOTP.
-- Mỗi code chỉ sử dụng một lần.
-- Chỉ lưu BCrypt hash.
-- =====================================================================

CREATE TABLE recovery_codes (
                                id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

                                user_id BIGINT NOT NULL,

                                code_hash VARCHAR(255) NOT NULL,

                                created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                used_at TIMESTAMPTZ,

                                CONSTRAINT fk_recovery_codes_user
                                    FOREIGN KEY (user_id)
                                        REFERENCES users(id)
                                        ON DELETE CASCADE
);


CREATE INDEX idx_recovery_codes_user_unused
    ON recovery_codes (user_id)
    WHERE used_at IS NULL;



-- =====================================================================
-- 4. ADMIN AUDIT LOG
-- =====================================================================
--
-- Không đặt FK cho target_user_id.
-- Nếu user bị xóa, audit log vẫn phải được giữ lại.
-- =====================================================================

CREATE TABLE admin_audit_log (
                                 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

                                 admin_username VARCHAR(100) NOT NULL,

                                 action VARCHAR(50) NOT NULL,

                                 target_user_id BIGINT,

                                 target_phone VARCHAR(255),

                                 detail VARCHAR(500),

                                 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);


CREATE INDEX idx_admin_audit_created
    ON admin_audit_log (created_at DESC);


CREATE INDEX idx_admin_audit_target
    ON admin_audit_log (target_user_id);



-- =====================================================================
-- 5. PASSKEY CREDENTIALS
-- =====================================================================
--
-- WebAuthn / Passkey.
-- Server chỉ giữ public key.
-- Private key nằm trên authenticator / thiết bị.
-- =====================================================================

CREATE TABLE passkey_credentials (
                                     id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

                                     user_id BIGINT NOT NULL,

                                     credential_id VARCHAR(1400) NOT NULL UNIQUE,

                                     user_handle VARCHAR(128) NOT NULL,

                                     public_key_cose BYTEA NOT NULL,

                                     sign_count BIGINT NOT NULL DEFAULT 0,

                                     transports VARCHAR(100),

                                     name VARCHAR(100) NOT NULL,

                                     created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                     last_used_at TIMESTAMPTZ,

                                     CONSTRAINT fk_passkey_credentials_user
                                         FOREIGN KEY (user_id)
                                             REFERENCES users(id)
                                             ON DELETE CASCADE
);


CREATE INDEX idx_passkey_credentials_user
    ON passkey_credentials (user_id);


CREATE INDEX idx_passkey_credentials_handle
    ON passkey_credentials (user_handle);


-- =====================================================================
-- END
-- =====================================================================