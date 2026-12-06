package com.doan.studyy.core.utils;

import com.doan.studyy.BuildConfig;

/**
 * Hang so dung chung: dia chi backend, timeout, key SharedPreferences va
 * duong dan cac endpoint.
 *
 * <p>{@link #BASE_URL} lay tu {@code BuildConfig.API_BASE_URL}, tuc la co the
 * doi khi build ma khong sua code:
 * <pre>
 * .\tools\build.ps1 -Tasks @('assembleDebug') `
 *     -GradleArgs @('-PstudyyApiBaseUrl=http://10.0.2.2:8081/api/v1/')
 * </pre>
 */
public final class Constants {

    /** Dia chi backend, luon ket thuc bang '/'. */
    public static final String BASE_URL = BuildConfig.API_BASE_URL;

    /**
     * Google Web Client ID (audience cua ID token). De trong khi chua cau hinh
     * — nut Google se bao ro thay vi gui request chac chan bi tu choi.
     */
    public static final String GOOGLE_WEB_CLIENT_ID = BuildConfig.GOOGLE_WEB_CLIENT_ID;

    // ---------------------------------------------------------------- timeouts

    public static final long CONNECT_TIMEOUT_SECONDS = 15L;
    public static final long READ_TIMEOUT_SECONDS = 30L;
    public static final long WRITE_TIMEOUT_SECONDS = 30L;
    public static final long CALL_TIMEOUT_SECONDS = 60L;

    // -------------------------------------------------------- SharedPreferences

    public static final String PREF_NAME = "studyy_prefs";

    public static final String KEY_ACCESS_TOKEN = "pref_access_token";
    public static final String KEY_REFRESH_TOKEN = "pref_refresh_token";
    public static final String KEY_TOKEN_TYPE = "pref_token_type";
    public static final String KEY_EXPIRES_AT = "pref_expires_at";
    public static final String KEY_USER_ID = "pref_user_id";

    /**
     * Ten hien thi va chu viet tat cua nguoi dang dang nhap.
     *
     * <p>Luu lai de avatar o header moi tab hien dung ngay khi mo man hinh, ma
     * khong phai goi {@code GET /auth/me} lai cho tung tab. Duoc cap nhat moi
     * lan server tra ve ho so (dang nhap, {@code /auth/me}, {@code PUT /users/me}).
     */
    public static final String KEY_USER_NAME = "pref_user_name";
    public static final String KEY_USER_INITIALS = "pref_user_initials";
    /** Phien ban anh dai dien tai len cua chinh minh (0 = chua co). */
    public static final String KEY_USER_AVATAR_VERSION = "pref_user_avatar_version";

    // --------------------------------------------------------------- endpoint

    public static final String PATH_REGISTER = "auth/register";
    public static final String PATH_TOTP_SETUP = "auth/totp/setup";
    public static final String PATH_TOTP_CONFIRM = "auth/totp/confirm";
    public static final String PATH_LOGIN = "auth/login";
    public static final String PATH_REFRESH = "auth/refresh";
    public static final String PATH_LOGOUT = "auth/logout";
    public static final String PATH_ME = "auth/me";
    public static final String PATH_PASSWORD_FORGOT = "auth/password/forgot";
    public static final String PATH_PASSWORD_RESET = "auth/password/reset";
    public static final String PATH_PASSWORD_CHANGE = "auth/password/change";
    public static final String PATH_GOOGLE_LOGIN = "auth/oauth/google";
    public static final String PATH_GOOGLE_PHONE = "auth/oauth/google/phone";
    public static final String PATH_GOOGLE_PHONE_RESUME = "auth/oauth/google/phone/resume";
    public static final String PATH_GOOGLE_PHONE_CONFIRM = "auth/oauth/google/phone/confirm";
    public static final String PATH_PASSKEY_LOGIN_OPTIONS = "auth/passkeys/login/options";
    public static final String PATH_PASSKEY_LOGIN_FINISH = "auth/passkeys/login/finish";
    public static final String PATH_PASSKEY_REGISTER_OPTIONS = "auth/passkeys/register/options";
    public static final String PATH_PASSKEY_REGISTER_FINISH = "auth/passkeys/register/finish";
    public static final String PATH_USERS_ME = "users/me";
    public static final String PATH_HEALTH = "health";

    // ---------------------------------------------------------------- headers

    public static final String HEADER_AUTHORIZATION = "Authorization";
    public static final String HEADER_CONTENT_TYPE = "Content-Type";
    public static final String CONTENT_TYPE_JSON = "application/json; charset=utf-8";
    public static final String BEARER_PREFIX = "Bearer ";

    private Constants() {
        throw new AssertionError("No instance for Constants");
    }
}
