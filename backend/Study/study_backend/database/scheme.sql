CREATE SCHEMA IF NOT EXISTS study;

CREATE TABLE IF NOT EXISTS study.study_sessions (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    -- ID user lấy từ Authentication Service
    user_id BIGINT NOT NULL,

    activity_type VARCHAR(30) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'WAITING',

    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    ended_at TIMESTAMPTZ,

    total_active_seconds BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,


    CONSTRAINT chk_study_sessions_activity_type
    CHECK (
        activity_type IN (
            'OUTSIDE_STUDY',
            'FLASHCARD',
            'TEST',
            'GROUP_STUDY'
            )
    ),

    CONSTRAINT chk_study_sessions_status
    CHECK (
        status IN (
            'WAITING',
            'STUDYING',
            'PAUSED',
            'COMPLETED',
            'CANCELLED'
        )
    ),

    CONSTRAINT chk_study_sessions_total_active_seconds
    CHECK ( total_active_seconds >= 0 ),

    CONSTRAINT chk_study_sessions_time
    CHECK (
              ended_at IS NULL
              OR ended_at >= started_at
          ),

    CONSTRAINT chk_study_sessions_finished_status
    CHECK (
    (
    status IN ('COMPLETED', 'CANCELLED')
    AND ended_at IS NOT NULL )
        OR (
    status IN ('WAITING', 'STUDYING', 'PAUSED')
    AND ended_at IS NULL
        )
    )
);

CREATE TABLE IF NOT EXISTS study.study_session_segments (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    session_id BIGINT NOT NULL,

    started_at TIMESTAMPTZ NOT NULL,

    ended_at TIMESTAMPTZ,

    duration_seconds BIGINT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,


    CONSTRAINT fk_study_session_segments_session
    FOREIGN KEY (session_id)
    REFERENCES study.study_sessions(id)
    ON DELETE CASCADE,


    CONSTRAINT chk_study_session_segments_time
    CHECK (
              ended_at IS NULL
              OR ended_at >= started_at
          ),

    CONSTRAINT chk_study_session_segments_duration
    CHECK (
              duration_seconds IS NULL
              OR duration_seconds >= 0
          ),

    CONSTRAINT chk_study_session_segments_state
    CHECK ( (
        ended_at IS NULL
        AND duration_seconds IS NULL
        )
            OR (
        ended_at IS NOT NULL
        AND duration_seconds IS NOT NULL
            )
        )
);

CREATE INDEX IF NOT EXISTS idx_study_sessions_user_id
    ON study.study_sessions(user_id);

CREATE INDEX IF NOT EXISTS idx_study_sessions_user_started_at
    ON study.study_sessions(user_id, started_at);

CREATE INDEX IF NOT EXISTS idx_study_sessions_activity_type
    ON study.study_sessions(activity_type);

CREATE INDEX IF NOT EXISTS idx_study_segments_session_id
    ON study.study_session_segments(session_id);

CREATE INDEX IF NOT EXISTS idx_study_segments_started_at
    ON study.study_session_segments(started_at);


-- Một user chỉ có tối đa 1 Study Session chưa kết thúc
CREATE UNIQUE INDEX IF NOT EXISTS uq_study_sessions_one_active_per_user
    ON study.study_sessions(user_id)
    WHERE status IN (
    'WAITING',
    'STUDYING',
    'PAUSED'
    );

-- Một session chỉ có tối đa 1 segment đang chạy
CREATE UNIQUE INDEX IF NOT EXISTS uq_study_segments_one_open_per_session
    ON study.study_session_segments(session_id)
    WHERE ended_at IS NULL;

