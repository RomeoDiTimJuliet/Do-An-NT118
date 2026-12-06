package com.doan.studyy.core.network.body;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code PATCH /tests/{id}} ({@code UpdateTestRequest}).
 * Truong {@code null} duoc {@code GsonFactory} bo qua khi serialize de ho tro cap nhat tung phan.
 */
public final class UpdateTestBody {

    @SerializedName("title")
    @Nullable
    private final String title;

    @SerializedName("description")
    @Nullable
    private final String description;

    @SerializedName("durationSeconds")
    @Nullable
    private final Integer durationSeconds;

    public UpdateTestBody(
            @Nullable String title,
            @Nullable String description,
            @Nullable Integer durationSeconds
    ) {
        this.title = title;
        this.description = description;
        this.durationSeconds = durationSeconds;
    }

    @Nullable
    public String getTitle() {
        return title;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    @Nullable
    public Integer getDurationSeconds() {
        return durationSeconds;
    }
}
