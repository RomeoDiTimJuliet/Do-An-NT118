package com.studyy.test.exception.question;

public class QuestionNotFoundException extends RuntimeException {

    public QuestionNotFoundException(Long questionId) {
        super(
                "Không tìm thấy câu hỏi với id = "
                        + questionId
        );
    }
}