package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Kết quả bước 2 của đăng nhập Google ({@code POST /auth/oauth/google/phone}
 * và {@code /phone/resume}).
 *
 * <p>Tài khoản **chưa kích hoạt** ở bước này: app phải vẽ QR từ
 * {@link #getTotp()} và gọi {@code /phone/confirm} thì mới có phiên thật.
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

    /** Gson cần constructor rỗng. */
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
