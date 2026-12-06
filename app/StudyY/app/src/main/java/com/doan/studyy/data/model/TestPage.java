package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Trang ket qua tu Spring {@code Page<T>} hoac {@code PagedModel<T>}.
 * Ho tro ca {@code totalElements} o goc lan ben trong {@code page.totalElements}.
 */
public final class TestPage<T> {

    @SerializedName("content")
    @Nullable
    private List<T> content;

    @SerializedName("totalElements")
    private long totalElements;

    @SerializedName("page")
    @Nullable
    private PageInfo page;

    @NonNull
    public List<T> getContent() {
        return content == null ? new ArrayList<>() : content;
    }

    public long getTotalElements() {
        if (totalElements > 0L) {
            return totalElements;
        }
        return page != null ? page.getTotalElements() : 0L;
    }

    @Nullable
    public PageInfo getPage() {
        return page;
    }

    public static final class PageInfo {

        @SerializedName("totalElements")
        private long totalElements;

        public long getTotalElements() {
            return totalElements;
        }
    }
}
