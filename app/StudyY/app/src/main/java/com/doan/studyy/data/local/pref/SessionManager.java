package com.doan.studyy.data.local.pref;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.TokenStore;
import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.features.calendar.data.CalendarRepository;
import com.doan.studyy.features.flashcard.data.FlashcardImageLoader;

import java.io.File;

/**
 * Lưu JWT access token, refresh token và user id vào {@code SharedPreferences}
 * để giữ trạng thái đăng nhập khi tắt app mở lại.
 *
 * <p>Đây là implementation thật của {@link TokenStore}. Tầng network chỉ biết
 * interface đó, nên phần refresh token kiểm thử được trên JVM.
 *
 * <p>Được tạo một lần trong {@code StudyYApplication} và truyền vào
 * {@code ApiClient.install(...)}.
 */
public final class SessionManager implements TokenStore {

    private static volatile SessionManager instance;

    private final Context appContext;
    private final SharedPreferences prefs;

    public SessionManager(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Instance dùng chung. Phải được khởi tạo trước qua {@link #install(Context)}
     * trong {@code StudyYApplication.onCreate()}.
     */
    @NonNull
    public static SessionManager get() {
        SessionManager current = instance;
        if (current == null) {
            throw new IllegalStateException(
                    "SessionManager chưa được khởi tạo. Gọi SessionManager.install(context) trước."
            );
        }
        return current;
    }

    @NonNull
    public static SessionManager install(@NonNull Context context) {
        SessionManager created = new SessionManager(context);
        instance = created;
        return created;
    }

    @Nullable
    @Override
    public String getAccessToken() {
        return emptyToNull(prefs.getString(Constants.KEY_ACCESS_TOKEN, null));
    }

    @Nullable
    @Override
    public String getRefreshToken() {
        return emptyToNull(prefs.getString(Constants.KEY_REFRESH_TOKEN, null));
    }

    @NonNull
    public String getTokenType() {
        return prefs.getString(Constants.KEY_TOKEN_TYPE, "Bearer");
    }

    /** Thời điểm access token hết hạn (epoch millis), 0 nếu chưa có. */
    public long getExpiresAt() {
        return prefs.getLong(Constants.KEY_EXPIRES_AT, 0L);
    }

    /** True khi access token còn hạn (trừ 30 giây để tránh gửi request vừa hết). */
    public boolean isAccessTokenValid() {
        long expiresAt = getExpiresAt();
        return expiresAt > 0 && System.currentTimeMillis() < expiresAt - 30_000L;
    }

    @Override
    public void saveSession(@NonNull AuthSession session) {
        long expiresAt = session.getExpiresInSeconds() > 0
                ? System.currentTimeMillis() + session.getExpiresInSeconds() * 1000L
                : 0L;

        prefs.edit()
                .putString(Constants.KEY_ACCESS_TOKEN, session.getAccessToken())
                .putString(Constants.KEY_REFRESH_TOKEN, session.getRefreshToken())
                .putString(Constants.KEY_TOKEN_TYPE, session.getTokenType())
                .putLong(Constants.KEY_EXPIRES_AT, expiresAt)
                .apply();
    }

    /** Lưu id người dùng để các màn hình khác biết mình đang xem ai. */
    public void saveUserId(long userId) {
        prefs.edit().putLong(Constants.KEY_USER_ID, userId).apply();
    }

    public long getUserId() {
        return prefs.getLong(Constants.KEY_USER_ID, 0L);
    }

    /** Lưu phiên bản ảnh đại diện của mình (0 = chưa có) để header hiện đúng ảnh ngay. */
    public void saveUserAvatarVersion(long version) {
        prefs.edit().putLong(Constants.KEY_USER_AVATAR_VERSION, Math.max(0L, version)).apply();
    }

    public long getUserAvatarVersion() {
        return prefs.getLong(Constants.KEY_USER_AVATAR_VERSION, 0L);
    }

    /**
     * Lưu tên hiển thị và chữ viết tắt để avatar ở header các tab hiện đúng.
     *
     * <p>Gọi mỗi khi server trả về hồ sơ: sau đăng nhập, {@code GET /auth/me},
     * và {@code PUT /users/me}. Không có bước này thì mỗi tab phải tự gọi
     * {@code /auth/me} chỉ để lấy hai chữ cái.
     */
    public void saveUserIdentity(@Nullable String displayName, @Nullable String initials) {

        SharedPreferences.Editor editor = prefs.edit();

        if (displayName == null || displayName.trim().isEmpty()) {
            editor.remove(Constants.KEY_USER_NAME);
        } else {
            editor.putString(Constants.KEY_USER_NAME, displayName.trim());
        }

        if (initials == null || initials.trim().isEmpty()) {
            editor.remove(Constants.KEY_USER_INITIALS);
        } else {
            editor.putString(Constants.KEY_USER_INITIALS, initials.trim());
        }

        editor.apply();
    }

    /** Tên hiển thị đã lưu; null khi chưa biết (ví dụ vừa cài app, chưa gọi API). */
    @Nullable
    public String getUserName() {
        return emptyToNull(prefs.getString(Constants.KEY_USER_NAME, null));
    }

    /** Chữ viết tắt cho avatar; null khi chưa biết. */
    @Nullable
    public String getUserInitials() {
        return emptyToNull(prefs.getString(Constants.KEY_USER_INITIALS, null));
    }

    @Override
    public boolean isLoggedIn() {
        String access = getAccessToken();
        return access != null && !access.isEmpty();
    }

    /** True khi có refresh token, tức là còn có thể xin access token mới. */
    public boolean canRefresh() {
        String refresh = getRefreshToken();
        return refresh != null && !refresh.isEmpty();
    }

    @Override
    public void clear() {
        // Giữ lại không xóa toàn bộ file để sau này còn key khác (cài đặt, theme...);
        // chỉ xóa đúng các key của phiên đăng nhập.
        // Rời phòng trước khi xóa token: lệnh đóng phiên học nhóm cần token để tới được server.
        com.doan.studyy.features.room.data.MeetingClient.leave();

        prefs.edit()
                .remove(Constants.KEY_ACCESS_TOKEN)
                .remove(Constants.KEY_REFRESH_TOKEN)
                .remove(Constants.KEY_TOKEN_TYPE)
                .remove(Constants.KEY_EXPIRES_AT)
                .remove(Constants.KEY_USER_ID)
                .remove(Constants.KEY_USER_NAME)
                .remove(Constants.KEY_USER_INITIALS)
                .remove(Constants.KEY_USER_AVATAR_VERSION)
                .apply();

        com.doan.studyy.features.group.data.GroupState.set(null);

        // Lịch lưu cục bộ là của tài khoản vừa thoát: không để người đăng nhập sau thấy hoặc đẩy lên.
        CalendarRepository.get(appContext).clear();

        // Đề, kết quả và flashcard cục bộ cũng là của tài khoản vừa thoát.
        FlashcardImageLoader.clear();
        com.doan.studyy.features.auth.data.AvatarLoader.clear();
        new Thread(() -> {
            try {
                StudyYDb.getInstance(appContext).clearAllTables();
            } catch (RuntimeException ignored) {
                // DB chưa mở được thì cũng không có gì để lộ.
            }
            File[] images = new File(appContext.getFilesDir(), "flashcard_images").listFiles();
            if (images != null) {
                for (File f : images) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
        }, "clear-local-data").start();
    }

    @Nullable
    private static String emptyToNull(@Nullable String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
