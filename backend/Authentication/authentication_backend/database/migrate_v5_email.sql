-- ==============================================================
-- StudyY Authentication Backend - Migration v5: email la dinh danh dang nhap
-- Target: PostgreSQL 16
--
-- Thay doi so voi v4:
--   1. users.email tro thanh MOT DINH DANH DANG NHAP (dang nhap duoc bang
--      email hoac so dien thoai).
--   2. Vi vay email phai duy nhat tren toan bang, so sanh khong phan biet
--      hoa/thuong -> thay index thuong bang UNIQUE INDEX tren lower(email).
--   3. Du lieu cu: chuan hoa trim + lower truoc khi tao index.
--
-- LUU Y: cot email VAN CHO PHEP NULL.
--   - Tai khoan Google chua lien ket so dien thoai co the chua co email
--     (truong hop hy huu: Google khong tra ve claim email).
--   - 8 tai khoan dang ky truoc v5 chua co email.
--   Rang buoc "bat buoc co email" duoc thuc thi o tang ung dung
--   (RegisterRequest @NotBlank + @Email), khong ep NOT NULL o DB de
--   migration khong pha vo du lieu dang chay.
--
-- Chay bang user cua ung dung:
--   su - postgres -c "psql -d studyy_dtb -f /tmp/migrate_v5_email.sql"
--
-- Script chay lai nhieu lan khong loi (idempotent).
-- ==============================================================

BEGIN;

-- ------------------------------------------------------------------
-- 1. Chuan hoa du lieu cu: bo khoang trang, dua ve chu thuong.
-- ------------------------------------------------------------------
UPDATE users
   SET email = lower(btrim(email))
 WHERE email IS NOT NULL
   AND email <> lower(btrim(email));

-- Email rong sau khi trim -> coi nhu khong co email.
UPDATE users
   SET email = NULL
 WHERE email = '';

-- ------------------------------------------------------------------
-- 2. Chan truong hop du lieu cu da co email trung (neu co, migration
--    dung lai va bao ro thay vi im lang xoa du lieu).
-- ------------------------------------------------------------------
DO $$
DECLARE
    conflicts INT;
BEGIN
    SELECT count(*) INTO conflicts
      FROM (
            SELECT lower(email)
              FROM users
             WHERE email IS NOT NULL
             GROUP BY 1
            HAVING count(*) > 1
           ) dup;

    IF conflicts > 0 THEN
        RAISE EXCEPTION
            'Co % email trung nhau trong bang users. Hay xu ly thu cong truoc khi chay migration v5.',
            conflicts;
    END IF;
END $$;

-- ------------------------------------------------------------------
-- 3. Thay index thuong bang UNIQUE index tren lower(email).
-- ------------------------------------------------------------------
DROP INDEX IF EXISTS idx_users_email_lower;

CREATE UNIQUE INDEX IF NOT EXISTS uq_users_email_lower
    ON users (lower(email))
    WHERE email IS NOT NULL;

COMMIT;

-- ==============================================================
-- Kiem tra sau khi chay:
--   SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'users';
--   SELECT count(*), count(email) FROM users;
-- ==============================================================
