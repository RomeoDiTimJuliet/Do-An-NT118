package com.example.demo.exception;

/**
 * 404 - Khong tim thay tai nguyen duoc yeu cau.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
