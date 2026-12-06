package com.doan.studyy.features.test.data.model;

import java.util.Objects;

public class QuestionItem {
    private final int index;
    private final int answer;
    private final boolean isFlagged;

    public QuestionItem(int index, int answer, boolean isFlagged) {
        this.index = index;
        this.answer = answer;
        this.isFlagged = isFlagged;
    }

    public int getIndex() {
        return index;
    }

    public int getAnswer() {
        return answer;
    }

    public boolean isFlagged() {
        return isFlagged;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        QuestionItem that = (QuestionItem) o;
        return index == that.index && answer == that.answer && isFlagged == that.isFlagged;
    }

    @Override
    public int hashCode() {
        return Objects.hash(index, answer, isFlagged);
    }
}
