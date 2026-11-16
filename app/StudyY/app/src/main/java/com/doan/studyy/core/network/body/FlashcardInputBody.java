package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Mot the khi tao hoac sua: {@code POST /sets/{id}/cards}, {@code PUT /cards/{id}}. */
public final class FlashcardInputBody {

    @SerializedName("term")
    @NonNull
    private final String term;

    @SerializedName("definition")
    @NonNull
    private final String definition;

    public FlashcardInputBody(@NonNull String term, @NonNull String definition) {
        this.term = term;
        this.definition = definition;
    }
}
