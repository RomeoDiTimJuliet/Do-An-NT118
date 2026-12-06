-- ==============================================================
-- Migration: anh dai dien tu tai len (PUT/DELETE /users/me/avatar, GET /users/{id}/avatar)
--
--   psql -U studyy_app -d studyy_dtb -f migrate_v9_avatar.sql
--
-- IDEMPOTENT. Anh luu truc tiep trong DB (toi da 2 MB, kiem tra o service), tach bang rieng
-- de truy van users khong phai doc noi dung anh.
-- ==============================================================

CREATE TABLE IF NOT EXISTS user_avatars (
    user_id      BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    content_type VARCHAR(50)  NOT NULL,
    data         BYTEA        NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
