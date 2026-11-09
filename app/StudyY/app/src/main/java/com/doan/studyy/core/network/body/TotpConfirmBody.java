package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /auth/totp/confirm}. */
public final class TotpConfirmBody {

    @SerializedName("phoneNumber")
    @NonNull
    private final String phoneNumber;

    @SerializedName("code")
    @NonNull
    private final String code;

    public TotpConfirmBody(@NonNull String phoneNumber, @NonNull String code) {
        this.phoneNumber = phoneNumber;
        this.code = code;
    }
}
