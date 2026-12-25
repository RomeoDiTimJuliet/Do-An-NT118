package com.studyy.test.exception.test;

public class TestAccessDeniedException extends RuntimeException {

    public TestAccessDeniedException() {
        super("Bạn không có quyền thao tác trên bộ kiểm tra này");
    }
}