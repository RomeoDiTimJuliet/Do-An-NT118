package com.example.demo.exception;

/**
 * 503 - Chua cau hinh tai khoan quan tri tren may chu
 * (thieu ADMIN_USERNAME / ADMIN_PASSWORD).
 */
public class AdminNotConfiguredException extends RuntimeException {

    public AdminNotConfiguredException(String message) {
        super(message);
    }
}
