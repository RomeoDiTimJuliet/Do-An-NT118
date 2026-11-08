package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.utils.JsonUtils;

import org.json.JSONObject;

/**
 * Ket qua buoc 2 cua dang nhap Google ({@code POST /auth/oauth/google/phone}
 * va {@code /phone/resume}).
 *
 * <p>Tai khoan **chua kich hoat** o buoc nay: app phai ve QR tu
 * {@link #getTotp()} va goi {@code /phone/confirm} thi moi co phien that.
 */
public final class GooglePhoneLinkResult {

    private final long userId;
    @Nullable private final String phoneNumber;
    @Nullable private final TotpSetup totp;

    public GooglePhoneLinkResult(long userId, @Nullable String phoneNumber, @Nullable TotpSetup totp) {
        this.userId = userId;
        this.phoneNumber = phoneNumber;
        this.totp = totp;
    }

    @NonNull
    public static GooglePhoneLinkResult fromJson(@NonNull JSONObject json) {
        JSONObject totpJson = JsonUtils.optObject(json, "totp");
        return new GooglePhoneLinkResult(
                JsonUtils.optLong(json, "userId", 0L),
                JsonUtils.optStringOrNull(json, "phoneNumber"),
                totpJson == null ? null : TotpSetup.fromJson(totpJson)
        );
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
