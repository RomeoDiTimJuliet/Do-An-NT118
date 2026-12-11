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

    /** Khop gioi han cua {@code ScheduleEventRequest}; dai hon thi server tra 400. */
    private static final int MAX_TITLE = 200;
    private static final int MAX_NOTE = 2000;

    @NonNull
    private static String cut(@NonNull String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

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

    @SerializedName("customDates")
    @NonNull
    private final List<String> customDates;

    @SerializedName("reminderMinutes")
    @Nullable
    private final Integer reminderMinutes;

    public ScheduleEventBody(
            @NonNull String title,
            @Nullable String note,
            long startMillis,
            long endMillis,
            int colorKey,
            @NonNull String recurrence,
            @Nullable List<Integer> weekdays,
            @Nullable List<String> customDates,
            @Nullable Integer reminderMinutes
    ) {
        this.title = cut(title, MAX_TITLE);
        this.note = note == null ? null : cut(note, MAX_NOTE);
        this.startAt = Instant.ofEpochMilli(startMillis).toString();
        this.endAt = Instant.ofEpochMilli(endMillis).toString();
        this.colorKey = colorKey;
        this.recurrence = recurrence;
        this.weekdays = weekdays == null ? new ArrayList<>() : new ArrayList<>(weekdays);
        this.customDates = customDates == null ? new ArrayList<>() : new ArrayList<>(customDates);
        this.reminderMinutes = reminderMinutes;
    }
}
