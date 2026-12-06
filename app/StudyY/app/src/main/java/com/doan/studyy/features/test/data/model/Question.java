package com.doan.studyy.features.test.data.model;

import androidx.annotation.Nullable;

public class Question {

    private long questionId;
    private int questionOrder;
    private String content;
    private String option1;
    private String option2;
    private String option3;
    private String option4;
    private int correctOption;
    @Nullable
    private long[] optionIds;

    public Question(String content,
                    String option1,
                    String option2,
                    String option3,
                    String option4,
                    int correctOption) {
        this.content = content;
        this.option1 = option1;
        this.option2 = option2;
        this.option3 = option3;
        this.option4 = option4;
        this.correctOption = correctOption;
    }

    public Question(long questionId,
                    int questionOrder,
                    String content,
                    String option1,
                    String option2,
                    String option3,
                    String option4,
                    int correctOption,
                    @Nullable long[] optionIds) {
        this.questionId = questionId;
        this.questionOrder = questionOrder;
        this.content = content;
        this.option1 = option1;
        this.option2 = option2;
        this.option3 = option3;
        this.option4 = option4;
        this.correctOption = correctOption;
        this.optionIds = optionIds;
    }

    public long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(long questionId) {
        this.questionId = questionId;
    }

    public int getQuestionOrder() {
        return questionOrder;
    }

    public void setQuestionOrder(int questionOrder) {
        this.questionOrder = questionOrder;
    }

    public String getContent() {
        return content;
    }

    public String getOption1() {
        return option1;
    }

    public String getOption2() {
        return option2;
    }

    public String getOption3() {
        return option3;
    }

    public String getOption4() {
        return option4;
    }

    public int getCorrectOption() {
        return correctOption;
    }

    @Nullable
    public long[] getOptionIds() {
        return optionIds;
    }

    public long getOptionId(int index) {
        if (optionIds == null || index < 0 || index >= optionIds.length) {
            return 0L;
        }
        return optionIds[index];
    }

    @Nullable
    public String getOptionText(int index) {
        switch (index) {
            case 0:
                return option1;
            case 1:
                return option2;
            case 2:
                return option3;
            case 3:
                return option4;
            default:
                return null;
        }
    }

    public int getOptionCount() {
        int count = 0;
        for (int i = 0; i < 4; i++) {
            String text = getOptionText(i);
            if (text != null && !text.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setOption1(String option1) {
        this.option1 = option1;
    }

    public void setOption2(String option2) {
        this.option2 = option2;
    }

    public void setOption3(String option3) {
        this.option3 = option3;
    }

    public void setOption4(String option4) {
        this.option4 = option4;
    }

    public void setCorrectOption(int correctOption) {
        this.correctOption = correctOption;
    }

    public void setOptionIds(@Nullable long[] optionIds) {
        this.optionIds = optionIds;
    }
}
