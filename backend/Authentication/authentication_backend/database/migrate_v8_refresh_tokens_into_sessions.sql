-- ==============================================================
-- Migration v8: consolidate refresh-token persistence
--
-- v7 (va truoc do) luu refresh token trong bang rieng `refresh_tokens`,
-- moi phien co the co nhieu dong lich su. v8 gop ve MOT cot
-- `auth_sessions.refresh_token_hash` (SHA-256 hex cua token hien hanh).
--
-- Vi khong co anh xa 1-1 an toan tu nhieu dong lich su sang mot hash
-- duy nhat, migration nay CO CHU DICH XOA DU LIEU PHIEN:
--   * xoa toan bo auth_sessions
--   * xoa bang refresh_tokens
-- Hau qua: moi nguoi dung phai dang nhap lai, va moi access JWT cu
-- mat hieu luc (vi JwtAuthenticationFilter doi hoi auth_sessions con
-- song). Du lieu tai khoan (users), recovery codes va passkey KHONG
-- bi anh huong.
--
-- Chay TRONG CUA SO BAO TRI, khi service authentication DA DUNG:
--   systemctl stop studyy-auth
--   psql -U studyy_app -d studyy_dtb \
--       -v ON_ERROR_STOP=1 \
--       -f database/migrate_v8_refresh_tokens_into_sessions.sql
--   systemctl start studyy-auth
--
-- PHAI chay migration TRUOC khi khoi dong JAR v8. Neu chay sau,
-- ung dung se loi vi thieu cot refresh_token_hash.
--
-- Rollback JAR KHONG khoi phuc du lieu: bang refresh_tokens da bi xoa
-- va khong the tao lai du lieu cu. Muon quay lui that su phai restore
-- tu backup PostgreSQL (deploy/backup.sh).
--
-- Script chay trong mot transaction va an toan khi chay lai.
-- ==============================================================

BEGIN;

DO $$
DECLARE
    has_auth_sessions BOOLEAN;
    had_refresh_hash BOOLEAN;
    had_legacy_table BOOLEAN;
    added_refresh_hash BOOLEAN := FALSE;
    has_unique_hash BOOLEAN;
BEGIN
    SELECT to_regclass(current_schema() || '.auth_sessions') IS NOT NULL
    INTO has_auth_sessions;

    IF NOT has_auth_sessions THEN
        RAISE EXCEPTION
            'Khong tim thay bang auth_sessions: day khong phai database v7. '
            'Voi database moi, chi can import database/schema.sql.';
    END IF;

    SELECT EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = 'auth_sessions'
          AND column_name = 'refresh_token_hash'
    )
    INTO had_refresh_hash;

    SELECT to_regclass(current_schema() || '.refresh_tokens') IS NOT NULL
    INTO had_legacy_table;

    IF NOT had_refresh_hash THEN
        ALTER TABLE auth_sessions
            ADD COLUMN refresh_token_hash VARCHAR(64);

        added_refresh_hash := TRUE;
    END IF;

    IF had_legacy_table THEN
        DROP TABLE refresh_tokens;
    END IF;

    -- Chi xoa khi that su dang chuyen tu schema cu; chay lai tren
    -- database da o v8 se khong dung vao phien moi tao.
    IF added_refresh_hash OR had_legacy_table THEN
        DELETE FROM auth_sessions;
    END IF;

    -- Trang thai migration do dang: cot da co nhung con NULL. Nhung
    -- dong nay khong bao gio khop duoc voi token nao nen xoa di de
    -- SET NOT NULL khong that bai giua chung.
    DELETE FROM auth_sessions
    WHERE refresh_token_hash IS NULL;

    ALTER TABLE auth_sessions
        ALTER COLUMN refresh_token_hash SET NOT NULL;

    -- Dam bao tinh duy nhat giong schema.sql (UNIQUE inline tao ra
    -- rang buoc auth_sessions_refresh_token_hash_key).
    SELECT EXISTS (
        SELECT 1
        FROM pg_index i
        JOIN pg_class t ON t.oid = i.indrelid
        JOIN pg_attribute a
             ON a.attrelid = t.oid
            AND a.attnum = ANY (i.indkey)
        WHERE t.oid = to_regclass(current_schema() || '.auth_sessions')
          AND i.indisunique
          AND i.indnatts = 1
          AND a.attname = 'refresh_token_hash'
    )
    INTO has_unique_hash;

    IF NOT has_unique_hash THEN
        ALTER TABLE auth_sessions
            ADD CONSTRAINT auth_sessions_refresh_token_hash_key
            UNIQUE (refresh_token_hash);
    END IF;
END
$$;

COMMIT;
