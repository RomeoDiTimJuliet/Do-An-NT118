package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Ket qua buoc 2 cua dang nhap Google ({@code POST /auth/oauth/google/phone}
 * va {@code /phone/resume}).
 *
 * <p>Tai khoan **chua kich hoat** o buoc nay: app phai ve QR tu
 * {@link #getTotp()} va goi {@code /phone/confirm} thi moi co phien that.
 */
public final class GooglePhoneLinkResult {

    @SerializedName("userId")
    private long userId;

    @SerializedName("phoneNumber")
    @Nullable
    private String phoneNumber;

    @SerializedName("totp")
    @Nullable
    private TotpSetup totp;

    /** Gson can constructor rong. */
    public GooglePhoneLinkResult() {
    }

    public GooglePhoneLinkResult(long userId, @Nullable String phoneNumber, @Nullable TotpSetup totp) {
        this.userId = userId;
        this.phoneNumber = phoneNumber;
        this.totp = totp;
    }

    public long getUserId() {
        return userId;
    }

    @Nullable
    public String getPhoneNumber() {
        return phoneNumber;
    }

    @Nullable
    public TotpSetup getTotp() {
        return totp;
    }

    @NonNull
    @Override
    public String toString() {
        return "GooglePhoneLinkResult{userId=" + userId
                + ", phoneNumber='" + phoneNumber + '\''
                + ", totp=" + (totp != null)
                + '}';
    }
}
