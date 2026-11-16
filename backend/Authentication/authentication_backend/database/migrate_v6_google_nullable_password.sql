-- ==============================================================
-- StudyY Authentication Backend - Migration v6: Google pending users
-- Target: PostgreSQL 16
--
-- Tai khoan tao bang Google chua co mat khau cho den khi nguoi dung
-- tuy chon dat mat khau sau nay. Source code va entity da cho phep
-- password_hash NULL; migration nay sua database production cu con
-- NOT NULL tu schema v1.
--
-- Chay mot lan tren database dang dung:
--   psql -U studyy_app -d studyy_dtb -f migrate_v6_google_nullable_password.sql
--
-- Migration idempotent: chay lai an toan.
-- ==============================================================

BEGIN;

ALTER TABLE users
    ALTER COLUMN password_hash DROP NOT NULL;

COMMIT;

-- Kiem tra:
--   SELECT is_nullable
--   FROM information_schema.columns
--   WHERE table_name = 'users' AND column_name = 'password_hash';
--   -- Ket qua phai la YES.
