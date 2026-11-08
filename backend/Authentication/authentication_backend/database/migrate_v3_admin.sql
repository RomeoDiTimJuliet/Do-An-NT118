-- ==============================================================
-- Migration: v2 (TOTP) -> v3 (trang quan tri)
--
-- CHI chay file nay neu database da import schema.sql v2.
-- Neu cai moi tu dau, chi can chay schema.sql - khong chay file nay.
--
-- Truoc khi chay:
--   pg_dump -U studyy_app studyy_dtb > backup-v2.sql
--
-- Chay:
--   psql -U studyy_app -d studyy_dtb -f migrate_v3_admin.sql
--
-- LUU Y: phai chay bang role cua ung dung (studyy_app), KHONG chay bang
-- postgres. Neu chay bang postgres, bang moi se thuoc so huu cua postgres
-- va ung dung se bao "permission denied for table admin_audit_log".
-- Neu da lo chay bang postgres, cap lai chu quyen:
--   ALTER TABLE admin_audit_log OWNER TO studyy_app;
--   ALTER SEQUENCE admin_audit_log_id_seq OWNER TO studyy_app;
-- ==============================================================

BEGIN;

-- 1. Cot khoa tai khoan do quan tri vien
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS locked_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS locked_reason VARCHAR(255);

-- 2. Bang nhat ky thao tac quan tri
CREATE TABLE IF NOT EXISTS admin_audit_log (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    admin_username VARCHAR(100) NOT NULL,

    action VARCHAR(50) NOT NULL,

    target_user_id BIGINT,

    target_phone VARCHAR(20),

    detail VARCHAR(500),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_admin_audit_created
    ON admin_audit_log (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_admin_audit_target
    ON admin_audit_log (target_user_id);

-- 3. Chi muc ho tro loc / tim kiem tren trang quan tri
CREATE INDEX IF NOT EXISTS idx_users_created_at
    ON users (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_users_locked
    ON users (is_locked)
    WHERE is_locked = TRUE;

COMMIT;
