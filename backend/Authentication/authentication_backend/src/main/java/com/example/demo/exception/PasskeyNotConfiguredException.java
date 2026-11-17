package com.example.demo.exception;

/**
 * 503 - May chu chua dat app.passkey.rp-id nen khong the dung ma khoa.
 */
public class PasskeyNotConfiguredException extends RuntimeException {

    public PasskeyNotConfiguredException(String message) {
        super(message);
    }
}
