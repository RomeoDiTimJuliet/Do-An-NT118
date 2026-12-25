package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body của {@code DELETE /users/me}.
 *
 * <p>Backend luôn đọc trường {@code password}; với tài khoản Google chưa đặt
 * mật khẩu thì gửi chuỗi rỗng thay vì bỏ hẳn trường.
 */
public final class DeleteAccountBody {

    @SerializedName("password")
    @NonNull
    private final String password;

    public DeleteAccountBody(@Nullable String password) {
        this.password = password == null ? "" : password;
    }
}
