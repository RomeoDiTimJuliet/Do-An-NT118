package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /tests} ({@code CreateTestRequest}). */
public final class CreateTestBody {

    @SerializedName("title")
    @NonNull
    private final String title;

    @SerializedName("description")
    @NonNull
    private final String description;

    @SerializedName("durationSeconds")
    private final int durationSeconds;

    public CreateTestBody(
            @NonNull String title,
            @NonNull String description,
            int durationSeconds
    ) {
        this.title = title;
        this.description = description;
        this.durationSeconds = durationSeconds;
    }

    @NonNull
    public String getTitle() {
        return title;
    }

    @NonNull
    public String getDescription() {
        return description;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }
}
