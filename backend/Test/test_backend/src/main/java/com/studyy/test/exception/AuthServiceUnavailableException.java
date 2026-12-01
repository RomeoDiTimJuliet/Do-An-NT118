package com.studyy.test.exception;

public class AuthServiceUnavailableException
        extends RuntimeException {

    public AuthServiceUnavailableException() {
        super(
                "Authentication service tạm thời không khả dụng"
        );
    }
}