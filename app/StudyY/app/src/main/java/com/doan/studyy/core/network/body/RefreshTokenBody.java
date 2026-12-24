package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/**
 * Body của {@code POST /auth/refresh} và {@code POST /auth/logout}.
 *
 * <p>Cả hai endpoint xác định phiên bằng chính refresh token trong body, không
 * dựa vào header {@code Authorization}. Nhờ vậy đăng xuất vẫn chạy được khi
 * access token đã hết hạn.
 */
public final class RefreshTokenBody {

    @SerializedName("refreshToken")
    @NonNull
    private final String refreshToken;

    public RefreshTokenBody(@NonNull String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
