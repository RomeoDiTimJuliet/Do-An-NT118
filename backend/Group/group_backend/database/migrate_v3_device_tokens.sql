-- Migration v3: Group service - token FCM cua thiet bi (thong bao day)
--
--   sudo -u postgres psql -d studyy_dtb -f migrate_v3_device_tokens.sql
--
-- IDEMPOTENT. Can schema.sql da chay; role ung dung can quyen tren bang moi.

CREATE TABLE IF NOT EXISTS grp.device_tokens (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT        NOT NULL,
    token       VARCHAR(512)  NOT NULL UNIQUE,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_device_tokens_user ON grp.device_tokens (user_id);

GRANT SELECT, INSERT, UPDATE, DELETE ON grp.device_tokens TO studyy_app;
