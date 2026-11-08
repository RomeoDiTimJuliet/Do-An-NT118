-- ==============================================================
-- StudyY Authentication Backend - Migration v4: Google Sign-In
-- Target: PostgreSQL 16
--
-- Thay doi so voi v3:
--   1. users.phone_number duoc phep NULL.
--      Tai khoan tao bang Google chua co so dien thoai cho den khi
--      nguoi dung hoan tat buoc "lien ket so dien thoai".
--      PostgreSQL cho phep nhieu gia tri NULL tren cot UNIQUE, nen
--      rang buoc "mot so dien thoai chi thuoc mot tai khoan" van dung.
--   2. Them users.google_sub  - dinh danh duy nhat cua Google (claim "sub").
--   3. Them users.email       - email do Google tra ve (chi luu khi da xac minh).
--   4. Them users.avatar_url  - anh dai dien Google (tuy chon).
--
-- Chay bang dung user cua ung dung de khong tao vat the thuoc so huu
-- cua postgres (xem bai hoc o migrate_v3_admin.sql):
--
--   su - studyy -c "psql -d studyy_dtb -f migrate_v4_google.sql"
--
-- Script chay lai nhieu lan khong loi (idempotent).
-- ==============================================================

BEGIN;

-- ------------------------------------------------------------------
-- 1. So dien thoai tro thanh tuy chon
-- ------------------------------------------------------------------
ALTER TABLE users
    ALTER COLUMN phone_number DROP NOT NULL;

-- ------------------------------------------------------------------
-- 2. Cot dinh danh Google
-- ------------------------------------------------------------------
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS google_sub VARCHAR(255),
    ADD COLUMN IF NOT EXISTS email VARCHAR(255),
    ADD COLUMN IF NOT EXISTS avatar_url VARCHAR(512);

-- Mot tai khoan Google chi gan voi dung mot nguoi dung.
-- UNIQUE cho phep nhieu NULL nen tai khoan dang ky bang so dien
-- thoai (google_sub IS NULL) khong bi anh huong.
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_google_sub
    ON users (google_sub)
    WHERE google_sub IS NOT NULL;

-- Email CHI de hien thi/tim kiem, khong dat UNIQUE.
-- Ly do: cung mot nguoi co the da dang ky bang so dien thoai truoc do.
-- Neu ep UNIQUE tren email thi lan dang nhap Google dau tien se loi
-- hoac (neu tu dong gop tai khoan) se cho phep chiem tai khoan chi
-- bang mot email Google trung ten. Uu tien an toan: khong gop tu dong.
CREATE INDEX IF NOT EXISTS idx_users_email_lower
    ON users (lower(email))
    WHERE email IS NOT NULL;

-- ------------------------------------------------------------------
-- 3. Rang buoc: tai khoan phai co it nhat mot dinh danh dang nhap
--    (so dien thoai hoac tai khoan Google).
-- ------------------------------------------------------------------
ALTER TABLE users
    DROP CONSTRAINT IF EXISTS chk_user_has_identity;

ALTER TABLE users
    ADD CONSTRAINT chk_user_has_identity
    CHECK (phone_number IS NOT NULL OR google_sub IS NOT NULL);

-- ------------------------------------------------------------------
-- 4. Nhat ky quan tri: target_phone co the chua email (tai khoan
--    Google chua lien ket so dien thoai) nen phai rong hon 20 ky tu.
-- ------------------------------------------------------------------
ALTER TABLE admin_audit_log
    ALTER COLUMN target_phone TYPE VARCHAR(255);

COMMIT;

-- ==============================================================
-- Kiem tra sau khi chay:
--   \d users
--   SELECT count(*) FILTER (WHERE google_sub IS NOT NULL) AS google_users,
--          count(*) FILTER (WHERE phone_number IS NULL)  AS chua_lien_ket_sdt
--     FROM users;
-- ==============================================================
