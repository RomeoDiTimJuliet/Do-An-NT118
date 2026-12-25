package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body của {@code PUT /users/me/phone}: số mới và mã TOTP hiện tại. */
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
