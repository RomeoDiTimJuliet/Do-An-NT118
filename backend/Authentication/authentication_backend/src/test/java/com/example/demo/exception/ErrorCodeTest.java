package com.example.demo.exception;

import com.example.demo.common.ApiResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ErrorCodeTest {
    @ParameterizedTest
    @CsvSource({
        "INVALID_CREDENTIALS, 401",
        "PHONE_NOT_VERIFIED, 403",
        "INVALID_REFRESH_TOKEN, 401",
        "TOTP_ALREADY_ENABLED, 409",
        "ACCOUNT_LOCKED, 403",
        "NOT_FOUND, 404",
        "TOO_MANY_ATTEMPTS, 429",
        "ADMIN_NOT_CONFIGURED, 503",
        "INVALID_GOOGLE_TOKEN, 401",
        "GOOGLE_NOT_CONFIGURED, 503",
        "PASSKEY_NOT_CONFIGURED, 503",
        "EMAIL_ALREADY_USED, 409"
    })
    void preservesHttpStatusAndMessage(ErrorCode code, int status) {
        String message = "Lỗi xác thực " + code;
        AppException ex = switch (code) {
            case EMAIL_ALREADY_USED -> new AppException.EmailAlreadyUsedException(message);
            case TOO_MANY_ATTEMPTS -> new AppException.TooManyAttemptsException(message);
            default -> new AppException(code, message);
        };
        assertEquals(code, ex.getErrorCode());
        var response = new GlobalExceptionHandler().handleAppException(ex);
        assertEquals(status, response.getStatusCode().value());
        assertEquals(new ApiResponse<Void>(false, message, null), response.getBody());
    }
}
