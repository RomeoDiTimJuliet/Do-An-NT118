package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/** Một trang thư viện, khớp {@code FlashcardPage}; {@code total} là tổng số bộ khớp bộ lọc. */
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
