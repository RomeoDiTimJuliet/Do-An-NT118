package com.example.demo.exception;

public class AppException extends RuntimeException {

    private final ErrorCode errorCode;

    public AppException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    // Spring matches noRollbackFor by exception type in LinkedAccountService.changePhone.
    public static final class EmailAlreadyUsedException extends AppException {
        public EmailAlreadyUsedException(String message) {
            super(ErrorCode.EMAIL_ALREADY_USED, message);
        }
    }

    public static final class TooManyAttemptsException extends AppException {
        public TooManyAttemptsException(String message) {
            super(ErrorCode.TOO_MANY_ATTEMPTS, message);
        }
    }
}
