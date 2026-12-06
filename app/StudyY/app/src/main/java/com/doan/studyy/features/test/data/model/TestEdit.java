package com.doan.studyy.features.test.data.model;

import androidx.annotation.Nullable;

public class TestEdit {
    private long testId;
    private String title;
    private int duration;
    private String description;
    private String firstQuestionTitle;
    private int questionCount;
    private boolean shuffleQuestions;
    private boolean shuffleAnswers;
    private boolean showResults;
    @Nullable
    private String status;
    @Nullable
    private String code;

    public TestEdit(String title, int duration, String description, String firstQuestionTitle, int questionCount, boolean shuffleQuestions, boolean shuffleAnswers, boolean showResults) {
        this.title = title;
        this.duration = duration;
        this.description = description;
        this.firstQuestionTitle = firstQuestionTitle;
        this.questionCount = questionCount;
        this.shuffleQuestions = shuffleQuestions;
        this.shuffleAnswers = shuffleAnswers;
        this.showResults = showResults;
    }

    public TestEdit(
            long testId,
            String title,
            int duration,
            String description,
            String firstQuestionTitle,
            int questionCount,
            boolean shuffleQuestions,
            boolean shuffleAnswers,
            boolean showResults,
            @Nullable String status,
            @Nullable String code
    ) {
        this.testId = testId;
        this.title = title;
        this.duration = duration;
        this.description = description;
        this.firstQuestionTitle = firstQuestionTitle;
        this.questionCount = questionCount;
        this.shuffleQuestions = shuffleQuestions;
        this.shuffleAnswers = shuffleAnswers;
        this.showResults = showResults;
        this.status = status;
        this.code = code;
    }

    public long getTestId() {
        return testId;
    }

    public void setTestId(long testId) {
        this.testId = testId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getDuration() {
        return duration;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getFirstQuestionTitle() {
        return firstQuestionTitle;
    }

    public void setFirstQuestionTitle(String firstQuestionTitle) {
        this.firstQuestionTitle = firstQuestionTitle;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(int questionCount) {
        this.questionCount = questionCount;
    }

    public boolean isShuffleQuestions() {
        return shuffleQuestions;
    }

    public void setShuffleQuestions(boolean shuffleQuestions) {
        this.shuffleQuestions = shuffleQuestions;
    }

    public boolean isShuffleAnswers() {
        return shuffleAnswers;
    }

    public void setShuffleAnswers(boolean shuffleAnswers) {
        this.shuffleAnswers = shuffleAnswers;
    }

    public boolean isShowResults() {
        return showResults;
    }

    public void setShowResults(boolean showResults) {
        this.showResults = showResults;
    }

    @Nullable
    public String getStatus() {
        return status;
    }

    public void setStatus(@Nullable String status) {
        this.status = status;
    }

    @Nullable
    public String getCode() {
        return code;
    }

    public void setCode(@Nullable String code) {
        this.code = code;
    }
}
