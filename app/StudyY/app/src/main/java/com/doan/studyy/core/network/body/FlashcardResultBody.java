package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Body của {@code POST /flashcards/sets/{id}/results}. */
public final class FlashcardResultBody {

    @SerializedName("masteredCardIds")
    @NonNull
    private final List<Long> masteredCardIds;

    @SerializedName("reviewCardIds")
    @NonNull
    private final List<Long> reviewCardIds;

    @SerializedName("durationSeconds")
    private final long durationSeconds;

    @SerializedName("studySessionId")
    @Nullable
    private final Long studySessionId;

    public FlashcardResultBody(
            @NonNull List<Long> masteredCardIds,
            @NonNull List<Long> reviewCardIds,
            long durationSeconds,
            @Nullable Long studySessionId
    ) {
        this.masteredCardIds = masteredCardIds;
        this.reviewCardIds = reviewCardIds;
        this.durationSeconds = durationSeconds;
        this.studySessionId = studySessionId;
    }
}
