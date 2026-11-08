-- ==============================================================
-- Migration: v1 (SMS OTP) -> v2 (TOTP)
--
-- CHI chay file nay neu database cua ban da import schema.sql v1
-- (co bang otp_challenges / password_reset_tokens).
-- Neu cai moi tu dau, chi can chay schema.sql - khong chay file nay.
--
-- Truoc khi chay: pg_dump -U studyy_app studyy_dtb > backup.sql
-- ==============================================================

BEGIN;

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS totp_secret VARCHAR(64),
    ADD COLUMN IF NOT EXISTS totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS totp_confirmed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS totp_last_used_step BIGINT,
    ADD COLUMN IF NOT EXISTS totp_failed_attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS totp_locked_until TIMESTAMPTZ;

ALTER TABLE users
    DROP CONSTRAINT IF EXISTS chk_user_totp_state,
    DROP CONSTRAINT IF EXISTS chk_user_totp_attempts;

ALTER TABLE users
    ADD CONSTRAINT chk_user_totp_state
        CHECK (totp_enabled = FALSE OR totp_confirmed_at IS NOT NULL),
    ADD CONSTRAINT chk_user_totp_attempts
        CHECK (totp_failed_attempts >= 0 AND totp_failed_attempts <= 5);

CREATE TABLE IF NOT EXISTS recovery_codes (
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

CREATE INDEX IF NOT EXISTS idx_recovery_codes_user_unused
    ON recovery_codes (user_id)
    WHERE used_at IS NULL;

-- Loai bo ha tang OTP SMS cua v1
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS otp_challenges;

-- Tai khoan da xac minh bang SMS o v1 khong co TOTP secret.
-- Dat lai co de nguoi dung enroll lai bang /api/v1/auth/totp/setup:
UPDATE users SET phone_verified = FALSE WHERE totp_enabled = FALSE;

COMMIT;