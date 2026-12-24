package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Sự kiện do server trả về, khớp {@code ScheduleEventResponse}. */
public final class ScheduleEventRemote {

    @SerializedName("id")
    @Nullable
    private String id;

    @SerializedName("title")
    @Nullable
    private String title;

    @SerializedName("note")
    @Nullable
    private String note;

    @SerializedName("startAt")
    @Nullable
    private String startAt;

    @SerializedName("endAt")
    @Nullable
    private String endAt;

    @SerializedName("colorKey")
    private int colorKey;

    @SerializedName("recurrence")
    @Nullable
    private String recurrence;

    @SerializedName("weekdays")
    @Nullable
    private List<Integer> weekdays;

    @SerializedName("customDates")
    @Nullable
    private List<String> customDates;

    @SerializedName("reminderMinutes")
    @Nullable
    private Integer reminderMinutes;

    @SerializedName("source")
    @Nullable
    private String source;

    @SerializedName("externalId")
    @Nullable
    private String externalId;

    public ScheduleEventRemote() {
    }

    @Nullable
    public String getId() {
        return id;
    }

    @Nullable
    public String getExternalId() {
        return externalId;
    }

    @Nullable
    public String getSource() {
        return source;
    }

    @Nullable public String getTitle() { return title; }
    @Nullable public String getNote() { return note; }
    @Nullable public String getStartAt() { return startAt; }
    @Nullable public String getEndAt() { return endAt; }
    public int getColorKey() { return colorKey; }
    @Nullable public String getRecurrence() { return recurrence; }
    @NonNull public List<Integer> getWeekdays() { return weekdays == null ? new ArrayList<>() : weekdays; }
    @NonNull public List<String> getCustomDates() { return customDates == null ? new ArrayList<>() : customDates; }
    @Nullable public Integer getReminderMinutes() { return reminderMinutes; }
}
