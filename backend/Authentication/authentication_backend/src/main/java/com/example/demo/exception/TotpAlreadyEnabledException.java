package com.example.demo.exception;

/**
 * Xay ra khi nguoi dung co gang thiet lap TOTP cho mot tai khoan
 * da bat TOTP truoc do.
 */
public class TotpAlreadyEnabledException
        extends RuntimeException {

    public TotpAlreadyEnabledException(String message) {
        super(message);
    }
}