package com.doan.studyy.core.network.body;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code PUT /flashcards/sets/{id}}. Truong null thi server giu nguyen. */
public final class FlashcardSetUpdateBody {

    @SerializedName("name")
    @Nullable
    private final String name;

    @SerializedName("description")
    @Nullable
    private final String description;

    @SerializedName("visibility")
    @Nullable
    private final String visibility;

    @SerializedName("folderId")
    @Nullable
    private final Long folderId;

    public FlashcardSetUpdateBody(
            @Nullable String name,
            @Nullable String description,
            @Nullable String visibility,
            @Nullable Long folderId
    ) {
        this.name = name;
        this.description = description;
        this.visibility = visibility;
        this.folderId = folderId;
    }
}
