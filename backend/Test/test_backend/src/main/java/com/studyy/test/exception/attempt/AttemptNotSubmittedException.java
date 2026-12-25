package com.studyy.test.exception.attempt;

public class AttemptNotSubmittedException
        extends RuntimeException {

    public AttemptNotSubmittedException() {
        super(
                "Bài làm chưa kết thúc nên chưa thể xem kết quả chi tiết"
        );
    }
}