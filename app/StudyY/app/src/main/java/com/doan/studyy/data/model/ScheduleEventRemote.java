package com.doan.studyy.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Su kien do server tra ve, khop {@code ScheduleEventResponse}. */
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
}
