package com.doan.studyy.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Mot the, khop {@code FlashcardResponse} cua study service. */
public final class FlashcardRemote {

    @SerializedName("id")
    private long id;

    @SerializedName("term")
    @Nullable
    private String term;

    @SerializedName("definition")
    @Nullable
    private String definition;

    @SerializedName("position")
    private int position;

    @SerializedName("hasFrontImage")
    private boolean hasFrontImage;

    @SerializedName("hasBackImage")
    private boolean hasBackImage;

    public long getId() {
        return id;
    }

    public String getTerm() {
        return term == null ? "" : term;
    }

    public String getDefinition() {
        return definition == null ? "" : definition;
    }

    public int getPosition() {
        return position;
    }

    public boolean hasFrontImage() {
        return hasFrontImage;
    }

    public boolean hasBackImage() {
        return hasBackImage;
    }
}
