-- ==============================================================
-- Migration v7: dang nhap bang ma khoa (passkey / WebAuthn)
--
-- Chay mot lan tren database da co (an toan khi chay lai).
--   psql -U studyy_app -d studyy_dtb -f database/migrate_v7_passkeys.sql
--
-- Sau khi chay, dat app.passkey.rp-id (xem application.example.properties).
-- Hoan tac: DROP TABLE passkey_credentials;
-- ==============================================================

CREATE TABLE IF NOT EXISTS passkey_credentials (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    -- Credential ID, base64url, duy nhat tren toan he thong
    credential_id VARCHAR(1400) NOT NULL,

    -- User handle (base64url) gui cho authenticator luc dang ky
    user_handle VARCHAR(128) NOT NULL,

    -- COSE_Key (CBOR)
    public_key_cose BYTEA NOT NULL,

    sign_count BIGINT NOT NULL DEFAULT 0,

    -- internal,hybrid,usb,... cach nhau bang dau phay
    transports VARCHAR(100),

    name VARCHAR(100) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    last_used_at TIMESTAMPTZ,

    CONSTRAINT uq_passkey_credential_id UNIQUE (credential_id),

    CONSTRAINT fk_passkey_credentials_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_passkey_credentials_user
    ON passkey_credentials (user_id);

CREATE INDEX IF NOT EXISTS idx_passkey_credentials_handle
    ON passkey_credentials (user_handle);
