package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Mot muc tieu hoc tap kem tien do, khop {@code StudyGoalResponse} cua study service.
 *
 * <p>{@code goalDate} la chuoi {@code yyyy-MM-dd} (Gson khong doc duoc
 * {@code LocalDate}); chi co gia tri khi {@code scope == DAILY}. {@code weekday}
 * theo quy uoc 1 = thu 2 ... 7 = chu nhat, chi co khi {@code scope == WEEKLY}.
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

    /** Khong bao gio null; mac dinh {@link StudyActivityType#OUTSIDE_STUDY}. */
    @NonNull
    public StudyActivityType getGoalType() {
        if (goalType != null) {
            try {
                return StudyActivityType.valueOf(goalType);
            } catch (IllegalArgumentException ignored) {
                // Loai moi tu server ma app chua biet: coi nhu hoc ngoai app.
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

    /** Ty le hoan thanh 0..100; muc tieu 0 giay tinh la 0. */
    public int getProgressPercent() {
        if (targetSeconds <= 0L) {
            return 0;
        }
        return (int) Math.min(100L, progressSeconds * 100L / targetSeconds);
    }
}
