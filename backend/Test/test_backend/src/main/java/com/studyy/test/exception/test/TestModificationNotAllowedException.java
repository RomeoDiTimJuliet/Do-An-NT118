package com.studyy.test.exception.test;

public class TestModificationNotAllowedException
        extends RuntimeException {

    public TestModificationNotAllowedException() {
        super(
                "Không thể thay đổi cấu trúc của bộ kiểm tra đã được xuất bản"
        );
    }
}