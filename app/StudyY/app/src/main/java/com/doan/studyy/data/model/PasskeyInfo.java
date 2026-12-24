package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Một mã khóa của người dùng (kết quả {@code POST /auth/passkeys/register/finish}). */
public final class PasskeyInfo {

    @SerializedName("id")
    private long id;

    @SerializedName("name")
    @Nullable
    private String name;

    /** Gson cần constructor rỗng. */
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
