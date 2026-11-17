package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code PUT /users/me/phone}: so moi va ma TOTP hien tai. */
public final class ChangePhoneBody {

    @SerializedName("newPhone")
    @NonNull
    private final String newPhone;

    @SerializedName("code")
    @NonNull
    private final String code;

    public ChangePhoneBody(@NonNull String newPhone, @NonNull String code) {
        this.newPhone = newPhone;
        this.code = code;
    }
}
