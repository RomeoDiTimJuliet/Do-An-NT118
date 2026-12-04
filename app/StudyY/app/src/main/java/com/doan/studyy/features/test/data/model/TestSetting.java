package com.doan.studyy.features.test.data.model;

public class TestSetting {
    private long testId;
    private String testName;
    private String duration;
    private String description;
    private boolean shuffleQuestions;
    private boolean shuffleAnswers;
    private boolean showResults;

    public TestSetting() {
    }

    public TestSetting(String testName, String duration, String description, boolean shuffleQuestions, boolean shuffleAnswers, boolean showResults) {
        this.testName = testName;
        this.duration = duration;
        this.description = description;
        this.shuffleQuestions = shuffleQuestions;
        this.shuffleAnswers = shuffleAnswers;
        this.showResults = showResults;
    }

    public TestSetting(long testId, String testName, String duration, String description, boolean shuffleQuestions, boolean shuffleAnswers, boolean showResults) {
        this.testId = testId;
        this.testName = testName;
        this.duration = duration;
        this.description = description;
        this.shuffleQuestions = shuffleQuestions;
        this.shuffleAnswers = shuffleAnswers;
        this.showResults = showResults;
    }

    public long getTestId() {
        return testId;
    }

    public void setTestId(long testId) {
        this.testId = testId;
    }

    public String getTestName() {
        return testName;
    }

    public void setTestName(String testName) {
        this.testName = testName;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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
}
