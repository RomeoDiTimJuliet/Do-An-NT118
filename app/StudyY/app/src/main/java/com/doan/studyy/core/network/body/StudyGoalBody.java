package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.StudyActivityType;
import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /study-goals}. */
public final class StudyGoalBody {

    @SerializedName("scope")
    @NonNull
    private final String scope;

    @SerializedName("goalDate")
    @Nullable
    private final String goalDate;

    @SerializedName("weekday")
    @Nullable
    private final Integer weekday;

    @SerializedName("goalType")
    @NonNull
    private final String goalType;

    @SerializedName("targetSeconds")
    private final long targetSeconds;

    @SerializedName("targetCount")
    private final int targetCount;

    @SerializedName("repeatInDay")
    private final boolean repeatInDay;

    private StudyGoalBody(
            @NonNull String scope,
            @Nullable String goalDate,
            @Nullable Integer weekday,
            @NonNull StudyActivityType type,
            long targetSeconds,
            int targetCount,
            boolean repeatInDay
    ) {
        this.scope = scope;
        this.goalDate = goalDate;
        this.weekday = weekday;
        this.goalType = type.name();
        this.targetSeconds = targetSeconds;
        this.targetCount = targetCount;
        this.repeatInDay = repeatInDay;
    }

    /** Muc tieu cho mot ngay cu the ({@code yyyy-MM-dd}). */
    @NonNull
    public static StudyGoalBody daily(
            @NonNull String date,
            @NonNull StudyActivityType type,
            long targetSeconds,
            int targetCount,
            boolean repeatInDay
    ) {
        return new StudyGoalBody("DAILY", date, null, type, targetSeconds, targetCount, repeatInDay);
    }

    /** Muc tieu lap hang tuan theo thu (1 = thu 2 ... 7 = chu nhat). */
    @NonNull
    public static StudyGoalBody weekly(
            int weekday,
            @NonNull StudyActivityType type,
            long targetSeconds,
            int targetCount,
            boolean repeatInDay
    ) {
        return new StudyGoalBody("WEEKLY", null, weekday, type, targetSeconds, targetCount, repeatInDay);
    }
}
