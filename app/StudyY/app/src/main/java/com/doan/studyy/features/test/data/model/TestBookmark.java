package com.doan.studyy.features.test.data.model;

public class TestBookmark {
    private int index;
    private int questionNumber;
    private String subtitle;

    public TestBookmark(int index, int questionNumber, String subtitle) {
        this.index = index;
        this.questionNumber = questionNumber;
        this.subtitle = subtitle;
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public int getQuestionNumber() {
        return questionNumber;
    }

    public void setQuestionNumber(int questionNumber) {
        this.questionNumber = questionNumber;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle;
    }
}
