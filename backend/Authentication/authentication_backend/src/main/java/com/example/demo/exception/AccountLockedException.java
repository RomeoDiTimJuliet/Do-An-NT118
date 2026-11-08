package com.example.demo.exception;

/**
 * 403 - Tai khoan da bi quan tri vien khoa.
 */
public class AccountLockedException extends RuntimeException {

    public AccountLockedException(String message) {
        super(message);
    }
}
