package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /auth/oauth/google/phone/confirm}. */
public final class GooglePhoneConfirmBody {

    @SerializedName("linkToken")
    @NonNull
    private final String linkToken;

    @SerializedName("code")
    @NonNull
    private final String code;

    public GooglePhoneConfirmBody(@NonNull String linkToken, @NonNull String code) {
        this.linkToken = linkToken;
        this.code = code;
    }
}
