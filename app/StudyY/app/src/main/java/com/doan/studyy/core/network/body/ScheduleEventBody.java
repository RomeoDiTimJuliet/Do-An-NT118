package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Noi dung su kien gui len server, khop {@code ScheduleEventRequest}.
 *
 * <p>Dung cho {@code PUT /schedule-events/{id}} va cho tung phan tu trong
 * {@link DeviceSyncBody}. Thoi gian la chuoi ISO-8601 UTC.
 */
public final class ScheduleEventBody {

    @SerializedName("title")
    @NonNull
    private final String title;

    @SerializedName("note")
    @Nullable
    private final String note;

    @SerializedName("startAt")
    @NonNull
    private final String startAt;

    @SerializedName("endAt")
    @NonNull
    private final String endAt;

    @SerializedName("colorKey")
    private final int colorKey;

    @SerializedName("recurrence")
    @NonNull
    private final String recurrence;

    @SerializedName("weekdays")
    @NonNull
    private final List<Integer> weekdays;

    public ScheduleEventBody(
            @NonNull String title,
            @Nullable String note,
            long startMillis,
            long endMillis,
            int colorKey,
            @NonNull String recurrence,
            @Nullable List<Integer> weekdays
    ) {
        this.title = title;
        this.note = note;
        this.startAt = Instant.ofEpochMilli(startMillis).toString();
        this.endAt = Instant.ofEpochMilli(endMillis).toString();
        this.colorKey = colorKey;
        this.recurrence = recurrence;
        this.weekdays = weekdays == null ? new ArrayList<>() : new ArrayList<>(weekdays);
    }
}
