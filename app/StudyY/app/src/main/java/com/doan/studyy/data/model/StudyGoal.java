package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Một mục tiêu học tập kèm tiến độ, khớp {@code StudyGoalResponse} của study service.
 *
 * <p>{@code goalDate} là chuỗi {@code yyyy-MM-dd} (Gson không đọc được
 * {@code LocalDate}); chỉ có giá trị khi {@code scope == DAILY}. {@code weekday}
 * theo quy ước 1 = thứ 2 ... 7 = chủ nhật, chỉ có khi {@code scope == WEEKLY}.
 */
public final class StudyGoal {

    public static final String SCOPE_DAILY = "DAILY";
    public static final String SCOPE_WEEKLY = "WEEKLY";

    @SerializedName("id")
    private long id;

    @SerializedName("scope")
    @Nullable
    private String scope;

    @SerializedName("goalDate")
    @Nullable
    private String goalDate;

    @SerializedName("weekday")
    @Nullable
    private Integer weekday;

    @SerializedName("goalType")
    @Nullable
    private String goalType;

    @SerializedName("targetSeconds")
    private long targetSeconds;

    @SerializedName("targetCount")
    private int targetCount;

    @SerializedName("repeatInDay")
    private boolean repeatInDay;

    @SerializedName("progressSeconds")
    private long progressSeconds;

    public StudyGoal() {
    }

    public long getId() {
        return id;
    }

    @NonNull
    public String getScope() {
        return scope == null ? SCOPE_DAILY : scope;
    }

    @Nullable
    public String getGoalDate() {
        return goalDate;
    }

    @Nullable
    public Integer getWeekday() {
        return weekday;
    }

    /** Không bao giờ null; mặc định {@link StudyActivityType#OUTSIDE_STUDY}. */
    @NonNull
    public StudyActivityType getGoalType() {
        if (goalType != null) {
            try {
                return StudyActivityType.valueOf(goalType);
            } catch (IllegalArgumentException ignored) {
                // Loại mới từ server mà app chưa biết: coi như học ngoài app.
            }
        }
        return StudyActivityType.OUTSIDE_STUDY;
    }

    public long getTargetSeconds() {
        return targetSeconds;
    }

    public int getTargetCount() {
        return targetCount;
    }

    public boolean isRepeatInDay() {
        return repeatInDay;
    }

    public long getProgressSeconds() {
        return progressSeconds;
    }

    /** Tỷ lệ hoàn thành 0..100; mục tiêu 0 giây tính là 0. */
    public int getProgressPercent() {
        if (targetSeconds <= 0L) {
            return 0;
        }
        return (int) Math.min(100L, progressSeconds * 100L / targetSeconds);
    }
}
