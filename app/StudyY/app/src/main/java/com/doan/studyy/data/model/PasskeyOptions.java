package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Yeu cau tao / dung ma khoa do server cap
 * ({@code POST /auth/passkeys/login/options} va {@code /register/options}).
 *
 * <p>{@link #getOptions()} la chuoi JSON dua thang cho Credential Manager.
 * {@link #getRequestId()} phai gui lai nguyen ven o buoc finish; server chi
 * chap nhan mot lan va het han sau vai phut.
 */
public final class PasskeyOptions {

    @SerializedName("requestId")
    @Nullable
    private String requestId;

    @SerializedName("options")
    @Nullable
    private String options;

    /** Gson can constructor rong. */
    public PasskeyOptions() {
    }

    public PasskeyOptions(@Nullable String requestId, @Nullable String options) {
        this.requestId = requestId;
        this.options = options;
    }

    @NonNull
    public String getRequestId() {
        return requestId == null ? "" : requestId;
    }

    @NonNull
    public String getOptions() {
        return options == null ? "" : options;
    }

    /** True khi du hai truong de goi Credential Manager. */
    public boolean isUsable() {
        return !getRequestId().isEmpty() && !getOptions().isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        // Khong in challenge ra log.
        return "PasskeyOptions{requestId=" + (getRequestId().isEmpty() ? "<empty>" : "<hidden>") + '}';
    }
}
