package com.doan.studyy.features.test.data.model;

import androidx.annotation.Nullable;

public class ReviewWrong {
    private int questionIndex;
    private long questionId;
    private String questionText;
    private String pickedOptionText;
    private String correctOptionText;
    @Nullable
    private String[] optionTexts;
    @Nullable
    private long[] optionIds;
    private int correctOptionIndex;

    public ReviewWrong(int questionIndex, String questionText, String pickedOptionText, String correctOptionText) {
        this.questionIndex = questionIndex;
        this.questionText = questionText;
        this.pickedOptionText = pickedOptionText;
        this.correctOptionText = correctOptionText;
    }

    public ReviewWrong(
            int questionIndex,
            long questionId,
            String questionText,
            String pickedOptionText,
            String correctOptionText,
            @Nullable String[] optionTexts,
            @Nullable long[] optionIds,
            int correctOptionIndex
    ) {
        this.questionIndex = questionIndex;
        this.questionId = questionId;
        this.questionText = questionText;
        this.pickedOptionText = pickedOptionText;
        this.correctOptionText = correctOptionText;
        this.optionTexts = optionTexts;
        this.optionIds = optionIds;
        this.correctOptionIndex = correctOptionIndex;
    }

    public int getQuestionIndex() {
        return questionIndex;
    }

    public void setQuestionIndex(int questionIndex) {
        this.questionIndex = questionIndex;
    }

    public long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(long questionId) {
        this.questionId = questionId;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getPickedOptionText() {
        return pickedOptionText;
    }

    public void setPickedOptionText(String pickedOptionText) {
        this.pickedOptionText = pickedOptionText;
    }

    public String getCorrectOptionText() {
        return correctOptionText;
    }

    public void setCorrectOptionText(String correctOptionText) {
        this.correctOptionText = correctOptionText;
    }

    @Nullable
    public String[] getOptionTexts() {
        return optionTexts;
    }

    public void setOptionTexts(@Nullable String[] optionTexts) {
        this.optionTexts = optionTexts;
    }

    @Nullable
    public long[] getOptionIds() {
        return optionIds;
    }

    public void setOptionIds(@Nullable long[] optionIds) {
        this.optionIds = optionIds;
    }

    public int getCorrectOptionIndex() {
        return correctOptionIndex;
    }

    public void setCorrectOptionIndex(int correctOptionIndex) {
        this.correctOptionIndex = correctOptionIndex;
    }
}
