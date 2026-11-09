package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /auth/password/forgot}. */
public final class ForgotPasswordBody {

    @SerializedName("phoneNumber")
    @NonNull
    private final String phoneNumber;

    public ForgotPasswordBody(@NonNull String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
}
