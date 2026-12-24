package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Mục lịch sử lượt làm bài của người dùng, khớp {@code AttemptMineItemResponse} từ {@code GET /attempts/mine}. */
public final class TestAttemptMineRemote {

    @SerializedName("attemptId")
    private long attemptId;

    @SerializedName("testId")
    private long testId;

    @SerializedName("title")
    @Nullable
    private String title;

    @SerializedName("correctCount")
    private int correctCount;

    @SerializedName("totalQuestions")
    private int totalQuestions;

    @SerializedName("submittedAt")
    @Nullable
    private String submittedAt;

    public long getAttemptId() {
        return attemptId;
    }

    public long getTestId() {
        return testId;
    }

    @NonNull
    public String getTitle() {
        return title == null ? "" : title;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    @Nullable
    public String getSubmittedAt() {
        return submittedAt;
    }

    public int getPercent() {
        return totalQuestions == 0 ? 0 : Math.round(correctCount * 100f / totalQuestions);
    }
}
