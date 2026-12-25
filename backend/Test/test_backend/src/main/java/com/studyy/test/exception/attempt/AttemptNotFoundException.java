package com.studyy.test.exception.attempt;

public class AttemptNotFoundException
        extends RuntimeException {

    public AttemptNotFoundException(Long attemptId) {
        super(
                "Không tìm thấy lần làm bài với id = "
                        + attemptId
        );
    }
}