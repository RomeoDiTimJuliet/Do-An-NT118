package com.studyy.test.exception.attempt;

public class AttemptExpiredException
        extends RuntimeException {

    public AttemptExpiredException() {
        super(
                "Đã hết thời gian làm bài"
        );
    }
}