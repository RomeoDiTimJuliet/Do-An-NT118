package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code DELETE /users/me}.
 *
 * <p>Backend luon doc truong {@code password}; voi tai khoan Google chua dat
 * mat khau thi gui chuoi rong thay vi bo han truong.
 */
public final class DeleteAccountBody {

    @SerializedName("password")
    @NonNull
    private final String password;

    public DeleteAccountBody(@Nullable String password) {
        this.password = password == null ? "" : password;
    }
}
