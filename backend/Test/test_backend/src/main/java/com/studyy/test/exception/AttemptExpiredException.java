package com.studyy.test.exception;

public class AttemptExpiredException
        extends RuntimeException {

    public AttemptExpiredException() {
        super(
                "Đã hết thời gian làm bài"
        );
    }
}