package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /auth/totp/setup}. */
public final class TotpSetupBody {

    @SerializedName("phoneNumber")
    @NonNull
    private final String phoneNumber;

    @SerializedName("password")
    @NonNull
    private final String password;

    public TotpSetupBody(@NonNull String phoneNumber, @NonNull String password) {
        this.phoneNumber = phoneNumber;
        this.password = password;
    }
}
