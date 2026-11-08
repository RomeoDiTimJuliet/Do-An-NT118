package com.example.demo.exception;

/**
 * 429 - Qua nhieu lan thu dang nhap quan tri trong thoi gian ngan.
 */
public class TooManyAttemptsException extends RuntimeException {

    public TooManyAttemptsException(String message) {
        super(message);
    }
}
