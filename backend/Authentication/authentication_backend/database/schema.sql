CREATE TABLE IF NOT EXISTS users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    phone_number VARCHAR(20) NOT NULL UNIQUE,

    password_hash VARCHAR(255) NOT NULL,

    last_name VARCHAR(100) NOT NULL,

    first_name VARCHAR (100) NOT NULL,

    phone_verified BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
    );


CREATE TABLE auth_sessions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_auth_sessions_user
    FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE,

    CONSTRAINT chk_session_expiry
    CHECK (expires_at > created_at)
);


CREATE TABLE refresh_tokens (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    session_id BIGINT NOT NULL,

    token_hash VARCHAR(64) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_refresh_tokens_session
    FOREIGN KEY (session_id)
    REFERENCES auth_sessions(id)
    ON DELETE CASCADE,

    CONSTRAINT chk_refresh_token_expiry
    CHECK (expires_at > created_at)
);


CREATE TABLE otp_challenges (
    id UUID PRIMARY KEY,

    user_id BIGINT NOT NULL,

    phone_number VARCHAR(20) NOT NULL,

    purpose VARCHAR(30) NOT NULL,

    otp_hash VARCHAR(255) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    verified_at TIMESTAMPTZ,

    attempt_count INT NOT NULL DEFAULT 0,

    CONSTRAINT fk_otp_user
    FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE,

    CONSTRAINT chk_otp_purpose
    CHECK (purpose IN ('REGISTER', 'PASSWORD_RESET')),

    CONSTRAINT chk_otp_expiry
    CHECK (expires_at > created_at),

    CONSTRAINT chk_otp_attempts
    CHECK (attempt_count >= 0 AND attempt_count <= 5)
);

CREATE TABLE password_reset_tokens (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    otp_challenge_id UUID NOT NULL UNIQUE,

    token_hash VARCHAR(64) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    used_at TIMESTAMPTZ,

    CONSTRAINT fk_password_reset_user
    FOREIGN KEY (user_id)
    REFERENCES users(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_password_reset_otp
    FOREIGN KEY (otp_challenge_id)
    REFERENCES otp_challenges(id)
    ON DELETE CASCADE,

    CONSTRAINT chk_password_reset_expiry
    CHECK (expires_at > created_at),

    CONSTRAINT chk_password_reset_used
    CHECK (used_at IS NULL OR used_at >= created_at)
);



