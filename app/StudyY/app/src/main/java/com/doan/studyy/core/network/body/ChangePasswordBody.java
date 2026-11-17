package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code POST /auth/password/change}.
 *
 * <p>{@code currentPassword} de {@code null} voi tai khoan Google chua dat mat
 * khau: Gson bo han truong null khoi JSON, nen backend hieu day la lan dat mat
 * khau dau tien thay vi doi mat khau sai.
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

    /** Chi gui khi tai khoan Google dat mat khau lan dau; null thi Gson bo truong. */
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
