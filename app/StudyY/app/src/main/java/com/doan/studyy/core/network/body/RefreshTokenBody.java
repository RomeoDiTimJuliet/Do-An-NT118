package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code POST /auth/refresh} va {@code POST /auth/logout}.
 *
 * <p>Ca hai endpoint xac dinh phien bang chinh refresh token trong body, khong
 * dua vao header {@code Authorization}. Nho vay dang xuat van chay duoc khi
 * access token da het han.
 */
public final class RefreshTokenBody {

    @SerializedName("refreshToken")
    @NonNull
    private final String refreshToken;

    public RefreshTokenBody(@NonNull String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
