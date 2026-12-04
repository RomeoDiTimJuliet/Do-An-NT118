package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.utils.JsonUtils;
import com.google.gson.annotations.SerializedName;

import org.json.JSONObject;

/**
 * Ket qua {@code POST /auth/register}.
 *
 * <p>Tai khoan luc nay **chua kich hoat** ({@code phoneVerified=false},
 * {@code verificationRequired=true}). App phai ve QR tu {@link #getTotp()}
 * va goi {@code /auth/totp/confirm} thi moi dang nhap duoc.
 */
public final class RegisterResult {

    @SerializedName("userId")
    private long userId;

    @SerializedName("phoneNumber")
    @Nullable
    private String phoneNumber;

    @SerializedName("email")
    @Nullable
    private String email;

    @SerializedName("phoneVerified")
    private boolean phoneVerified;

    /** Mac dinh true: thieu truong nay thi chua the coi la da kich hoat. */
    @SerializedName("verificationRequired")
    private boolean verificationRequired = true;

    @SerializedName("totp")
    @Nullable
    private TotpSetup totp;

    /** Gson can constructor rong. */
    public RegisterResult() {
    }

    public RegisterResult(
            long userId,
            @Nullable String phoneNumber,
            @Nullable String email,
            boolean phoneVerified,
            boolean verificationRequired,
            @Nullable TotpSetup totp
    ) {
        this.userId = userId;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.phoneVerified = phoneVerified;
        this.verificationRequired = verificationRequired;
        this.totp = totp;
    }

    @NonNull
    public static RegisterResult fromJson(@NonNull JSONObject json) {
        JSONObject totpJson = JsonUtils.optObject(json, "totp");
        return new RegisterResult(
                JsonUtils.optLong(json, "userId", 0L),
                JsonUtils.optStringOrNull(json, "phoneNumber"),
                JsonUtils.optStringOrNull(json, "email"),
                JsonUtils.optBoolean(json, "phoneVerified", false),
                JsonUtils.optBoolean(json, "verificationRequired", true),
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
    public String getEmail() {
        return email;
    }

    public boolean isPhoneVerified() {
        return phoneVerified;
    }

    /** True khi con phai goi {@code /auth/totp/confirm}. */
    public boolean isVerificationRequired() {
        return verificationRequired;
    }

    /** Secret + URI de ve QR; null neu backend khong tra ve. */
    @Nullable
    public TotpSetup getTotp() {
        return totp;
    }

    @NonNull
    @Override
    public String toString() {
        return "RegisterResult{userId=" + userId
                + ", phoneVerified=" + phoneVerified
                + ", verificationRequired=" + verificationRequired
                + ", totp=" + (totp != null)
                + '}';
    }
}
