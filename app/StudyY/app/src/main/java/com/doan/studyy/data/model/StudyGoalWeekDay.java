package com.doan.studyy.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Tom tat mot ngay trong tuan de to mau o thu; khop {@code StudyGoalWeekDay} cua backend. */
public final class StudyGoalWeekDay {

    @SerializedName("date")
    @Nullable
    private String date;

    @SerializedName("hasGoal")
    private boolean hasGoal;

    @SerializedName("targetSeconds")
    private long targetSeconds;

    public StudyGoalWeekDay() {
    }

    /** Ngay dang {@code yyyy-MM-dd}. */
    @Nullable
    public String getDate() {
        return date;
    }

    public boolean hasGoal() {
        return hasGoal;
    }

    public long getTargetSeconds() {
        return targetSeconds;
    }
}
