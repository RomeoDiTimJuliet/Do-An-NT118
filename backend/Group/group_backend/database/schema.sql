-- StudyY Group | PostgreSQL 16
-- Khoi tao tren database moi, khong dung de nang cap database cu.

BEGIN;

-- Nhom hoc, thanh vien, chan, tin nhan. Khong co FK sang bang cua service khac:
-- user_id den tu JWT cua Authentication.

CREATE SCHEMA IF NOT EXISTS grp;

CREATE TABLE IF NOT EXISTS grp.study_groups (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code           VARCHAR(8)   NOT NULL UNIQUE,   -- ma moi, dung de chia se
    owner_user_id  BIGINT       NOT NULL,
    name           VARCHAR(100) NOT NULL,
    description    VARCHAR(500) NOT NULL DEFAULT '',
    max_members    INTEGER      NOT NULL DEFAULT 50 CHECK (max_members BETWEEN 2 AND 500),
    password_hash  VARCHAR(100),                   -- NULL = nhom cong khai
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at     TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS grp.group_members (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id      BIGINT       NOT NULL REFERENCES grp.study_groups (id) ON DELETE CASCADE,
    user_id       BIGINT       NOT NULL,
    display_name  VARCHAR(100) NOT NULL,
    role          VARCHAR(10)  NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('OWNER', 'MEMBER')),
    joined_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (group_id, user_id)
);
CREATE INDEX IF NOT EXISTS idx_group_members_user ON grp.group_members (user_id);

CREATE TABLE IF NOT EXISTS grp.group_blocks (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id    BIGINT       NOT NULL REFERENCES grp.study_groups (id) ON DELETE CASCADE,
    user_id     BIGINT       NOT NULL,
    user_name   VARCHAR(100) NOT NULL,
    blocked_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (group_id, user_id)
);

CREATE TABLE IF NOT EXISTS grp.group_messages (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id        BIGINT        NOT NULL REFERENCES grp.study_groups (id) ON DELETE CASCADE,
    sender_user_id  BIGINT        NOT NULL,
    sender_name     VARCHAR(100)  NOT NULL,
    content         VARCHAR(2000) NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    deleted_at      TIMESTAMPTZ,
    attachment_name VARCHAR(200),
    attachment_type VARCHAR(100),
    attachment_size INTEGER
);
CREATE INDEX IF NOT EXISTS idx_group_messages_group ON grp.group_messages (group_id, id);

CREATE TABLE IF NOT EXISTS grp.group_message_files (
    message_id  BIGINT PRIMARY KEY REFERENCES grp.group_messages (id) ON DELETE CASCADE,
    data        BYTEA  NOT NULL
);

-- Token FCM
CREATE TABLE IF NOT EXISTS grp.device_tokens (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT        NOT NULL,
    token       VARCHAR(512)  NOT NULL UNIQUE,
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_device_tokens_user ON grp.device_tokens (user_id);

COMMIT;
