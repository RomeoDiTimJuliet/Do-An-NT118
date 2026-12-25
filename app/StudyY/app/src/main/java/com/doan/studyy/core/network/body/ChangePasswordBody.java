package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body của {@code POST /auth/password/change}.
 *
 * <p>{@code currentPassword} để {@code null} với tài khoản Google chưa đặt mật
 * khẩu: Gson bỏ hẳn trường null khỏi JSON, nên backend hiểu đây là lần đặt mật
 * khẩu đầu tiên thay vì đổi mật khẩu sai.
 */
public final class ChangePasswordBody {

    @SerializedName("currentPassword")
    @Nullable
    private final String currentPassword;

    @SerializedName("newPassword")
    @NonNull
    private final String newPassword;

    @SerializedName("confirmPassword")
    @NonNull
    private final String confirmPassword;

    /** Chỉ gửi khi tài khoản Google đặt mật khẩu lần đầu; null thì Gson bỏ trường. */
    @SerializedName("totpCode")
    @Nullable
    private final String totpCode;

    public ChangePasswordBody(
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String currentPassword,
            @Nullable String totpCode
    ) {
        this.newPassword = newPassword;
        this.confirmPassword = confirmPassword;
        this.currentPassword = currentPassword == null || currentPassword.isEmpty()
                ? null
                : currentPassword;
        this.totpCode = totpCode == null || totpCode.trim().isEmpty()
                ? null
                : totpCode.trim();
    }
}
