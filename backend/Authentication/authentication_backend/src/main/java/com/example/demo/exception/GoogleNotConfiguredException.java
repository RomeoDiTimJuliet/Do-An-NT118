package com.example.demo.exception;

/**
 * 503 - May chu chua dat app.google.client-id nen khong the
 * xac minh ID token cua Google.
 */
public class GoogleNotConfiguredException extends RuntimeException {

    public GoogleNotConfiguredException(String message) {
        super(message);
    }
}
