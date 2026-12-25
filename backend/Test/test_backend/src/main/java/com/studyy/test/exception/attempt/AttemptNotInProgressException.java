package com.studyy.test.exception.attempt;

public class AttemptNotInProgressException
        extends RuntimeException {

    public AttemptNotInProgressException() {
        super(
                "Lần làm bài này đã kết thúc"
        );
    }
}