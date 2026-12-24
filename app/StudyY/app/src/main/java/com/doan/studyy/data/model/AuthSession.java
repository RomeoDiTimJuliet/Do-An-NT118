package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Cặp token trả về từ {@code /auth/login}, {@code /auth/refresh} và
 * {@code /auth/oauth/google}.
 *
 * <p>Access token sống 15 phút; refresh token sống 7 ngày và **bị thay mỗi lần
 * refresh**, nên app phải lưu cả hai sau mỗi lần gọi {@code /auth/refresh}.
 *
 * <p>Hai trường {@code tokenType} và {@code expiresInSeconds} có giá trị mặc
 * định để model vẫn dùng được khi backend bỏ hai trường này.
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

    /** Gson cần constructor rỗng. */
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

    /** True khi cả hai token đều rỗng, tức là không dùng để đăng nhập được. */
    public boolean isEmpty() {
        return getAccessToken().isEmpty() && getRefreshToken().isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        // Không in token thật ra log.
        return "AuthSession{tokenType='" + getTokenType() + '\''
                + ", expiresInSeconds=" + expiresInSeconds
                + ", accessToken=" + (getAccessToken().isEmpty() ? "<empty>" : "<hidden>")
                + '}';
    }
}
