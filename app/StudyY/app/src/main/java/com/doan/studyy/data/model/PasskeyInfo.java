package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Mot ma khoa cua nguoi dung (ket qua {@code POST /auth/passkeys/register/finish}). */
public final class PasskeyInfo {

    @SerializedName("id")
    private long id;

    @SerializedName("name")
    @Nullable
    private String name;

    /** Gson can constructor rong. */
    public PasskeyInfo() {
    }

    public long getId() {
        return id;
    }

    @NonNull
    public String getName() {
        return name == null ? "" : name;
    }
}
