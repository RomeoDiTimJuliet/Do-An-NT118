package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.AuthSession;

/**
 * Noi tang network doc va ghi phien dang nhap.
 *
 * <p>Tach thanh interface de {@link ApiClient} khong phu thuoc Android
 * {@code SharedPreferences} — nho vay phan refresh token va gan header
 * {@code Authorization} kiem thu duoc tren JVM bang {@code MockWebServer}.
 * Implementation that la
 * {@link com.doan.studyy.data.local.pref.SessionManager}.
 */
public interface TokenStore {

    /** Access token hien tai, hoac null neu chua dang nhap. */
    @Nullable
    String getAccessToken();

    /** Refresh token hien tai, hoac null neu chua dang nhap. */
    @Nullable
    String getRefreshToken();

    /**
     * Luu cap token moi. Goi sau {@code /auth/login}, {@code /auth/refresh}
     * va cac endpoint tra ve {@code session}.
     */
    void saveSession(@NonNull AuthSession session);

    /** Xoa sach phien (dang xuat, refresh that bai, token bi thu hoi). */
    void clear();

    /** True khi da co access token. */
    boolean isLoggedIn();
}
