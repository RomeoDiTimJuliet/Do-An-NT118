package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Thu muc gom cac bo the, khop {@code FlashcardFolderResponse}. */
public final class FlashcardFolderRemote {

    @SerializedName("id")
    private long id;

    @SerializedName("name")
    @Nullable
    private String name;

    public long getId() {
        return id;
    }

    @NonNull
    public String getName() {
        return name == null ? "" : name;
    }
}
