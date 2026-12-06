package com.doan.studyy.features.test.data.model;

import androidx.annotation.Nullable;

public class TestDetails {
    private long testId;
    private String code;
    private String title;
    private int questionCount;
    private int durationSeconds;
    private int minutes;
    private String subject;
    private String status;
    private boolean owner;

    public TestDetails(String title, int questionCount, int minutes, String subject) {
        this.title = title;
        this.questionCount = questionCount;
        this.minutes = minutes;
        this.durationSeconds = Math.max(0, minutes) * 60;
        this.subject = subject;
    }

    public TestDetails(
            long testId,
            @Nullable String code,
            String title,
            int questionCount,
            int durationSeconds,
            int minutes,
            String subject,
            @Nullable String status,
            boolean owner
    ) {
        this.testId = testId;
        this.code = code;
        this.title = title;
        this.questionCount = questionCount;
        this.durationSeconds = durationSeconds;
        this.minutes = minutes;
        this.subject = subject;
        this.status = status;
        this.owner = owner;
    }

    public long getTestId() {
        return testId;
    }

    public void setTestId(long testId) {
        this.testId = testId;
    }

    @Nullable
    public String getCode() {
        return code;
    }

    public void setCode(@Nullable String code) {
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(int questionCount) {
        this.questionCount = questionCount;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public int getMinutes() {
        return minutes;
    }

    public void setMinutes(int minutes) {
        this.minutes = minutes;
    }

    // this is the description of the test
    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    @Nullable
    public String getStatus() {
        return status;
    }

    public void setStatus(@Nullable String status) {
        this.status = status;
    }

    public boolean isOwner() {
        return owner;
    }

    public void setOwner(boolean owner) {
        this.owner = owner;
    }
}
