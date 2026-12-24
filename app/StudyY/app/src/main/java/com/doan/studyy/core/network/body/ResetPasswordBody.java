package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body của {@code POST /auth/password/reset}. */
public final class ResetPasswordBody {

    @SerializedName("phoneNumber")
    @NonNull
    private final String phoneNumber;

    @SerializedName("code")
    @NonNull
    private final String code;

    @SerializedName("newPassword")
    @NonNull
    private final String newPassword;

    @SerializedName("confirmPassword")
    @NonNull
    private final String confirmPassword;

    /**
     * Tạo dữ liệu đặt lại mật khẩu.
     *
     * @param code mã 6 số trong Google Authenticator <strong>hoặc</strong> một mã khôi phục
     *             ({@code XXXXX-XXXXX})
     */
    public ResetPasswordBody(
            @NonNull String phoneNumber,
            @NonNull String code,
            @NonNull String newPassword,
            @NonNull String confirmPassword
    ) {
        this.phoneNumber = phoneNumber;
        this.code = code;
        this.newPassword = newPassword;
        this.confirmPassword = confirmPassword;
    }
}
