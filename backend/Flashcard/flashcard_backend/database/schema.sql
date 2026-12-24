-- StudyY Flashcard | PostgreSQL 16
-- Khoi tao tren database moi, khong dung de nang cap database cu.

BEGIN;

CREATE SCHEMA IF NOT EXISTS study;

CREATE TABLE IF NOT EXISTS study.flashcard_folders (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    -- ID user tu Authentication Service (khong co FK cross-service)
    user_id BIGINT NOT NULL,

    name VARCHAR(100) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_flashcard_folders_user
    ON study.flashcard_folders(user_id);

CREATE TABLE IF NOT EXISTS study.flashcard_sets (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    version BIGINT NOT NULL DEFAULT 0,

    user_id BIGINT NOT NULL,

    folder_id BIGINT
        REFERENCES study.flashcard_folders(id) ON DELETE SET NULL,

    name VARCHAR(200) NOT NULL,

    description VARCHAR(2000),

    -- PRIVATE: chi chu so huu thay. PUBLIC: moi nguoi xem va hoc duoc.
    visibility VARCHAR(10) NOT NULL DEFAULT 'PUBLIC',

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_flashcard_sets_visibility
    CHECK ( visibility IN ('PRIVATE', 'PUBLIC') )
);

CREATE INDEX IF NOT EXISTS idx_flashcard_sets_user
    ON study.flashcard_sets(user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_flashcard_sets_public
    ON study.flashcard_sets(created_at DESC)
    WHERE visibility = 'PUBLIC';

CREATE TABLE IF NOT EXISTS study.flashcards (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    set_id BIGINT NOT NULL
        REFERENCES study.flashcard_sets(id) ON DELETE CASCADE,

    term VARCHAR(500) NOT NULL,

    definition VARCHAR(2000) NOT NULL,

    -- Thu tu trong bo, bat dau tu 0
    sort_order INTEGER NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_flashcards_set
    ON study.flashcards(set_id, sort_order);

-- Trang thai ghi nho hien tai cua tung the voi tung user
CREATE TABLE IF NOT EXISTS study.flashcard_progress (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    card_id BIGINT NOT NULL
        REFERENCES study.flashcards(id) ON DELETE CASCADE,

    status VARCHAR(10) NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_flashcard_progress UNIQUE (user_id, card_id),

    CONSTRAINT chk_flashcard_progress_status
    CHECK ( status IN ('MASTERED', 'REVIEW') )
);

-- Xoa the/bo the loc theo card_id (cascade) nen can index bat dau bang card_id
CREATE INDEX IF NOT EXISTS idx_flashcard_progress_card
    ON study.flashcard_progress(card_id);

-- Ket qua tung luot hoc
CREATE TABLE IF NOT EXISTS study.flashcard_study_results (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    set_id BIGINT NOT NULL
        REFERENCES study.flashcard_sets(id) ON DELETE CASCADE,

    mastered_count INTEGER NOT NULL DEFAULT 0,

    review_count INTEGER NOT NULL DEFAULT 0,

    duration_seconds BIGINT NOT NULL DEFAULT 0,

    -- Phien hoc (Time service) tuong ung; khong co FK cross-service
    study_session_id BIGINT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_flashcard_results_counts
    CHECK ( mastered_count >= 0 AND review_count >= 0 AND duration_seconds >= 0 )
);

CREATE INDEX IF NOT EXISTS idx_flashcard_results_user_set
    ON study.flashcard_study_results(user_id, set_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_flashcard_results_set
    ON study.flashcard_study_results(set_id);

-- Anh mat truoc va mat sau cua the
CREATE TABLE IF NOT EXISTS study.flashcard_images (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    card_id BIGINT NOT NULL
        REFERENCES study.flashcards(id) ON DELETE CASCADE,

    side VARCHAR(5) NOT NULL,

    content_type VARCHAR(30) NOT NULL,

    data BYTEA NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_flashcard_images UNIQUE (card_id, side),

    CONSTRAINT chk_flashcard_images_side
    CHECK ( side IN ('FRONT', 'BACK') )
);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'studyy_app') THEN
        GRANT USAGE ON SCHEMA study TO studyy_app;
        GRANT SELECT, INSERT, UPDATE, DELETE
            ON ALL TABLES IN SCHEMA study TO studyy_app;
        GRANT USAGE, SELECT
            ON ALL SEQUENCES IN SCHEMA study TO studyy_app;
    END IF;
END
$$;

COMMIT;
