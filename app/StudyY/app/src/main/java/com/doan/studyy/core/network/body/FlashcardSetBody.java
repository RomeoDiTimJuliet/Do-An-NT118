package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Body của {@code POST /flashcards/sets}. server luôn ghi PUBLIC bất kể {@code visibility}. */
public final class FlashcardSetBody {

    @SerializedName("name")
    @NonNull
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

    @SerializedName("cards")
    @NonNull
    private final List<FlashcardInputBody> cards;

    public FlashcardSetBody(
            @NonNull String name,
            @Nullable String description,
            @Nullable String visibility,
            @Nullable Long folderId,
            @NonNull List<FlashcardInputBody> cards
    ) {
        this.name = name;
        this.description = description;
        this.visibility = visibility;
        this.folderId = folderId;
        this.cards = cards;
    }
}
