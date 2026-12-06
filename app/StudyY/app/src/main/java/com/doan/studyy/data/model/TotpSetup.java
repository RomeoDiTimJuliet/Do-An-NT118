package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.utils.JsonUtils;
import com.google.gson.annotations.SerializedName;

import org.json.JSONObject;

/**
 * Du lieu de ve ma QR cho Google Authenticator.
 *
 * <p>{@code otpauthUri} da chua secret nen app chi can render QR tu URI nay.
 * {@code secret} tra ve rieng de nguoi dung nhap tay khi camera hong.
 *
 * <p>Cac truong {@code issuer}/{@code algorithm}/{@code digits}/
 * {@code periodSeconds} co mac dinh theo RFC 6238 khi backend khong gui.
 */
public final class TotpSetup {

    @SerializedName("userId")
    private long userId;

    @SerializedName("phoneNumber")
    @Nullable
    private String phoneNumber;

    @SerializedName("secret")
    @Nullable
    private String secret = "";

    @SerializedName("otpauthUri")
    @Nullable
    private String otpauthUri = "";

    @SerializedName("issuer")
    @Nullable
    private String issuer = "StudyY";

    @SerializedName("algorithm")
    @Nullable
    private String algorithm = "SHA1";

    @SerializedName("digits")
    private int digits = 6;

    @SerializedName("periodSeconds")
    private int periodSeconds = 30;

    /** Gson can constructor rong. */
    public TotpSetup() {
    }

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
        return secret == null ? "" : secret;
    }

    /** {@code otpauth://totp/...} — render QR truc tiep tu chuoi nay. */
    @NonNull
    public String getOtpauthUri() {
        return otpauthUri == null ? "" : otpauthUri;
    }

    @NonNull
    public String getIssuer() {
        return issuer == null || issuer.isEmpty() ? "StudyY" : issuer;
    }

    @NonNull
    public String getAlgorithm() {
        return algorithm == null || algorithm.isEmpty() ? "SHA1" : algorithm;
    }

    public int getDigits() {
        return digits <= 0 ? 6 : digits;
    }

    public int getPeriodSeconds() {
        return periodSeconds <= 0 ? 30 : periodSeconds;
    }

    /** Secret nhom theo 4 ky tu de de doc khi nhap tay. */
    @NonNull
    public String getFormattedSecret() {
        String raw = getSecret();
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            if (i > 0 && i % 4 == 0) {
                builder.append(' ');
            }
            builder.append(raw.charAt(i));
        }
        return builder.toString();
    }

    @NonNull
    @Override
    public String toString() {
        return "TotpSetup{userId=" + userId
                + ", phoneNumber='" + phoneNumber + '\''
                + ", issuer='" + getIssuer() + '\''
                + ", digits=" + getDigits()
                + ", periodSeconds=" + getPeriodSeconds()
                + '}';
    }
}
