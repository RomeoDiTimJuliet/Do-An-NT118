package com.doan.studyy.data.model;

import androidx.annotation.NonNull;

import com.doan.studyy.core.utils.JsonUtils;

import org.json.JSONObject;

/**
 * Cap token tra ve tu {@code /auth/login}, {@code /auth/refresh} va
 * {@code /auth/oauth/google}.
 *
 * <p>Access token song 15 phut; refresh token song 7 ngay va **bi thay moi lan
 * refresh**, nen app phai luu ca hai sau moi lan goi {@code /auth/refresh}.
 */
public final class AuthSession {

    private final String accessToken;
    private final String refreshToken;
    private final String tokenType;
    private final long expiresInSeconds;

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
    public static AuthSession fromJson(@NonNull JSONObject json) {
        return new AuthSession(
                JsonUtils.optString(json, "accessToken", ""),
                JsonUtils.optString(json, "refreshToken", ""),
                JsonUtils.optString(json, "tokenType", "Bearer"),
                JsonUtils.optLong(json, "expiresInSeconds", 900L)
        );
    }

    @NonNull
    public String getAccessToken() {
        return accessToken;
    }

    @NonNull
    public String getRefreshToken() {
        return refreshToken;
    }

    @NonNull
    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    /** True khi ca hai token deu rong, tuc la khong dung de dang nhap duoc. */
    public boolean isEmpty() {
        return accessToken.isEmpty() && refreshToken.isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        // Khong in token that ra log.
        return "AuthSession{tokenType='" + tokenType + '\''
                + ", expiresInSeconds=" + expiresInSeconds
                + ", accessToken=" + (accessToken.isEmpty() ? "<empty>" : "<hidden>")
                + '}';
    }
}
