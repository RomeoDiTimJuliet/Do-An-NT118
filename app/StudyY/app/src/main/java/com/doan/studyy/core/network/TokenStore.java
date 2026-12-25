package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.AuthSession;

/**
 * Nơi tầng network đọc và ghi phiên đăng nhập.
 *
 * <p>Tách thành interface để {@link ApiClient} không phụ thuộc Android
 * {@code SharedPreferences} — nhờ vậy phần refresh token và gắn header
 * {@code Authorization} kiểm thử được trên JVM bằng {@code MockWebServer}.
 * Implementation thật là
 * {@link com.doan.studyy.data.local.pref.SessionManager}.
 */
public interface TokenStore {

    /** Access token hiện tại, hoặc null nếu chưa đăng nhập. */
    @Nullable
    String getAccessToken();

    /** Refresh token hiện tại, hoặc null nếu chưa đăng nhập. */
    @Nullable
    String getRefreshToken();

    /**
     * Lưu cặp token mới. Gọi sau {@code /auth/login}, {@code /auth/refresh}
     * và các endpoint trả về {@code session}.
     */
    void saveSession(@NonNull AuthSession session);

    /** Xóa sạch phiên (đăng xuất, refresh thất bại, token bị thu hồi). */
    void clear();

    /** True khi đã có access token. */
    boolean isLoggedIn();
}
