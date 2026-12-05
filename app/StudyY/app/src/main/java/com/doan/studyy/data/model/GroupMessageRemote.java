package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Tin nhan nhom, khop {@code MessageView}. */
public final class GroupMessageRemote {

    @SerializedName("id")
    private long id;

    @SerializedName("senderName")
    @Nullable
    private String senderName;

    @SerializedName("content")
    @Nullable
    private String content;

    /** ISO-8601 (UTC). */
    @SerializedName("createdAt")
    @Nullable
    private String createdAt;

    @SerializedName("mine")
    private boolean mine;

    public long getId() {
        return id;
    }

    @NonNull
    public String getSenderName() {
        return senderName == null ? "" : senderName;
    }

    @NonNull
    public String getContent() {
        return content == null ? "" : content;
    }

    @Nullable
    public String getCreatedAt() {
        return createdAt;
    }

    public boolean isMine() {
        return mine;
    }
}
