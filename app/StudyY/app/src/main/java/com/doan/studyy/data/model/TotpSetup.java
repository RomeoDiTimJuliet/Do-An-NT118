package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.utils.JsonUtils;

import org.json.JSONObject;

/**
 * Du lieu de ve ma QR cho Google Authenticator.
 *
 * <p>{@code otpauthUri} da chua secret nen app chi can render QR tu URI nay.
 * {@code secret} tra ve rieng de nguoi dung nhap tay khi camera hong.
 */
public final class TotpSetup {

    private final long userId;
    @Nullable private final String phoneNumber;
    private final String secret;
    private final String otpauthUri;
    private final String issuer;
    private final String algorithm;
    private final int digits;
    private final int periodSeconds;

    public TotpSetup(
            long userId,
            @Nullable String phoneNumber,
            @NonNull String secret,
            @NonNull String otpauthUri,
            @NonNull String issuer,
            @NonNull String algorithm,
            int digits,
            int periodSeconds
    ) {
        this.userId = userId;
        this.phoneNumber = phoneNumber;
        this.secret = secret;
        this.otpauthUri = otpauthUri;
        this.issuer = issuer;
        this.algorithm = algorithm;
        this.digits = digits;
        this.periodSeconds = periodSeconds;
    }

    @NonNull
    public static TotpSetup fromJson(@NonNull JSONObject json) {
        return new TotpSetup(
                JsonUtils.optLong(json, "userId", 0L),
                JsonUtils.optStringOrNull(json, "phoneNumber"),
                JsonUtils.optString(json, "secret", ""),
                JsonUtils.optString(json, "otpauthUri", ""),
                JsonUtils.optString(json, "issuer", "StudyY"),
                JsonUtils.optString(json, "algorithm", "SHA1"),
                JsonUtils.optInt(json, "digits", 6),
                JsonUtils.optInt(json, "periodSeconds", 30)
        );
    }

    public long getUserId() {
        return userId;
    }

    @Nullable
    public String getPhoneNumber() {
        return phoneNumber;
    }

    /** Khoa bi mat de nhap tay vao ung dung Authenticator. */
    @NonNull
    public String getSecret() {
        return secret;
    }

    /** {@code otpauth://totp/...} — render QR truc tiep tu chuoi nay. */
    @NonNull
    public String getOtpauthUri() {
        return otpauthUri;
    }

    @NonNull
    public String getIssuer() {
        return issuer;
    }

    @NonNull
    public String getAlgorithm() {
        return algorithm;
    }

    public int getDigits() {
        return digits;
    }

    public int getPeriodSeconds() {
        return periodSeconds;
    }

    /** Secret nhom theo 4 ky tu de de doc khi nhap tay. */
    @NonNull
    public String getFormattedSecret() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < secret.length(); i++) {
            if (i > 0 && i % 4 == 0) {
                builder.append(' ');
            }
            builder.append(secret.charAt(i));
        }
        return builder.toString();
    }

    @NonNull
    @Override
    public String toString() {
        return "TotpSetup{userId=" + userId
                + ", phoneNumber='" + phoneNumber + '\''
                + ", issuer='" + issuer + '\''
                + ", digits=" + digits
                + ", periodSeconds=" + periodSeconds
                + '}';
    }
}
