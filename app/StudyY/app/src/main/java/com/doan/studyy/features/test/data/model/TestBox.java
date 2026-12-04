package com.doan.studyy.features.test.data.model;

import androidx.annotation.Nullable;

public class TestBox {
    private String id;
    private long testId;
    private long attemptId;
    private String code;
    private String title;
    private String description;
    private String status;
    private boolean owner;
    private int questionCount;
    private int durationSeconds;

    public TestBox(String id, String title, String description) {
        this.id = id;
        this.testId = parseIdSafely(id);
        this.title = title;
        this.description = description;
    }

    public TestBox(
            long testId,
            long attemptId,
            @Nullable String code,
            @Nullable String title,
            @Nullable String description,
            @Nullable String status,
            boolean owner,
            int questionCount,
            int durationSeconds
    ) {
        this.id = String.valueOf(testId);
        this.testId = testId;
        this.attemptId = attemptId;
        this.code = code;
        this.title = title;
        this.description = description;
        this.status = status;
        this.owner = owner;
        this.questionCount = questionCount;
        this.durationSeconds = durationSeconds;
    }

    private static long parseIdSafely(@Nullable String raw) {
        if (raw == null) {
            return 0L;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return 0L;
        }
        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
        this.testId = parseIdSafely(id);
    }

    public long getTestId() {
        return testId;
    }

    public void setTestId(long testId) {
        this.testId = testId;
        this.id = String.valueOf(testId);
    }

    public long getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(long attemptId) {
        this.attemptId = attemptId;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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
}
