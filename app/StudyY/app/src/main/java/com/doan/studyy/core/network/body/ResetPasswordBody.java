package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code POST /auth/password/reset}.
 *
 * @param code ma 6 so trong Google Authenticator **hoac** mot ma khoi phuc
 *             ({@code XXXXX-XXXXX})
 */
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
