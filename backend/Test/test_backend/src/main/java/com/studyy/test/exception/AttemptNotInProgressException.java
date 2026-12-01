package com.studyy.test.exception;

public class AttemptNotInProgressException
        extends RuntimeException {

    public AttemptNotInProgressException() {
        super(
                "Lần làm bài này đã kết thúc"
        );
    }
}