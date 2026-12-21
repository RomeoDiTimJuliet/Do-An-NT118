package com.example.demo.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),
    PHONE_NOT_VERIFIED(HttpStatus.FORBIDDEN),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED),
    TOTP_ALREADY_ENABLED(HttpStatus.CONFLICT),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN),
    NOT_FOUND(HttpStatus.NOT_FOUND),
    TOO_MANY_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS),
    ADMIN_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE),
    INVALID_GOOGLE_TOKEN(HttpStatus.UNAUTHORIZED),
    GOOGLE_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE),
    PASSKEY_NOT_CONFIGURED(HttpStatus.SERVICE_UNAVAILABLE),
    EMAIL_ALREADY_USED(HttpStatus.CONFLICT);

    private final HttpStatus status;

    ErrorCode(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
