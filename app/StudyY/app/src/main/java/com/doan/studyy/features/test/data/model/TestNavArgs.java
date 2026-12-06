package com.doan.studyy.features.test.data.model;

/** Cac khoa Bundle va hang so dieu huong dung chung trong module Test. */
public final class TestNavArgs {

    public static final String ARG_TEST_ID = "testId";
    public static final String ARG_ATTEMPT_ID = "attemptId";
    public static final String ARG_IS_OWNER = "isOwner";
    public static final String ARG_TEST_STATUS = "testStatus";
    public static final String ARG_RETRY_WRONG = "retryWrong";
    public static final String ARG_READ_ONLY = "readOnly";
    public static final String ARG_START_INDEX = "startIndex";
    public static final String ARG_FINISHED = "finished";
    public static final String ARG_BOOKMARK = "bookmark";
    public static final String ARG_NOT_FINISHED = "not finished";

    public static final long LOCAL_DRAFT_EID = -1L;

    private TestNavArgs() {
        throw new AssertionError("No instance for TestNavArgs");
    }
}
