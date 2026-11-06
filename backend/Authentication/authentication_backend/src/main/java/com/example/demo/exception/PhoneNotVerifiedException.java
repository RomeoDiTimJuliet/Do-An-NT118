package com.example.demo.exception;

public class PhoneNotVerifiedException extends RuntimeException {

    public PhoneNotVerifiedException(String message) {
        super(message);
    }
}
