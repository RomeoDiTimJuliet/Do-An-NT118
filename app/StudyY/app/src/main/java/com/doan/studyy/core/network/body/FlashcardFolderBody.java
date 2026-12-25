package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body tạo hoặc đổi tên thư mục: {@code POST/PUT /flashcards/folders}. */
public final class FlashcardFolderBody {

    @SerializedName("name")
    @NonNull
    private final String name;

    public FlashcardFolderBody(@NonNull String name) {
        this.name = name;
    }
}
