package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Cap token tra ve tu {@code /auth/login}, {@code /auth/refresh} va
 * {@code /auth/oauth/google}.
 *
 * <p>Access token song 15 phut; refresh token song 7 ngay va **bi thay moi lan
 * refresh**, nen app phai luu ca hai sau moi lan goi {@code /auth/refresh}.
 *
 * <p>Hai truong {@code tokenType} va {@code expiresInSeconds} co gia tri mac
 * dinh de model van dung duoc khi backend bo hai truong nay.
 */
public final class AuthSession {

    @SerializedName("accessToken")
    @Nullable
    private String accessToken = "";

    @SerializedName("refreshToken")
    @Nullable
    private String refreshToken = "";

    @SerializedName("tokenType")
    @Nullable
    private String tokenType = "Bearer";

    @SerializedName("expiresInSeconds")
    private long expiresInSeconds = 900L;

    /** Gson can constructor rong. */
    public AuthSession() {
    }

    public AuthSession(
            @NonNull String accessToken,
            @NonNull String refreshToken,
            @NonNull String tokenType,
            long expiresInSeconds
    ) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = tokenType;
        this.expiresInSeconds = expiresInSeconds;
    }

    @NonNull
    public String getAccessToken() {
        return accessToken == null ? "" : accessToken;
    }

    @NonNull
    public String getRefreshToken() {
        return refreshToken == null ? "" : refreshToken;
    }

    @NonNull
    public String getTokenType() {
        return tokenType == null || tokenType.isEmpty() ? "Bearer" : tokenType;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    /** True khi ca hai token deu rong, tuc la khong dung de dang nhap duoc. */
    public boolean isEmpty() {
        return getAccessToken().isEmpty() && getRefreshToken().isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        // Khong in token that ra log.
        return "AuthSession{tokenType='" + getTokenType() + '\''
                + ", expiresInSeconds=" + expiresInSeconds
                + ", accessToken=" + (getAccessToken().isEmpty() ? "<empty>" : "<hidden>")
                + '}';
    }
}
