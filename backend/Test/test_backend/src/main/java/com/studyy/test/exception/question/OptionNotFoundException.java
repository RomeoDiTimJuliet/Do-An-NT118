package com.studyy.test.exception.question;

public class OptionNotFoundException extends RuntimeException {

    public OptionNotFoundException(Long optionId) {
        super(
                "Không tìm thấy đáp án với id = "
                        + optionId
        );
    }
}