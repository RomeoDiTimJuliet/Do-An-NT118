package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Mot trang thu vien, khop {@code FlashcardPage}; {@code total} la tong so bo khop bo loc. */
public final class FlashcardPage {

    @SerializedName("items")
    @Nullable
    private List<FlashcardSetRemote> items;

    @SerializedName("total")
    private long total;

    @SerializedName("page")
    private int page;

    @SerializedName("size")
    private int size;

    @NonNull
    public List<FlashcardSetRemote> getItems() {
        return items == null ? new ArrayList<>() : items;
    }

    public long getTotal() {
        return total;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }
}
