package com.studyy.test.exception.test;

public class TestNotFoundException
        extends RuntimeException {

    public TestNotFoundException(Long testId) {
        super(
                "Không tìm thấy bộ kiểm tra với id = "
                        + testId
        );
    }

    public TestNotFoundException(String code) {
        super(
                "Không tìm thấy bộ kiểm tra với mã = "
                        + code
        );
    }
}