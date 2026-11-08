package com.example.demo.exception;

/**
 * 401 - Google ID token khong hop le, het han hoac khong dung
 * audience cua ung dung StudyY.
 */
public class InvalidGoogleTokenException extends RuntimeException {

    public InvalidGoogleTokenException(String message) {
        super(message);
    }
}
