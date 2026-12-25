package com.doan.studyy.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiService;
import com.doan.studyy.core.network.TokenStore;
import com.doan.studyy.core.network.body.LoginBody;
import com.doan.studyy.core.network.body.RegisterBody;
import com.doan.studyy.core.utils.ValidationUtils;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.GoogleRegisterResult;
import com.doan.studyy.data.model.PasskeyInfo;
import com.doan.studyy.data.model.PasskeyOptions;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.model.User;

import java.util.Map;

/**
 * Tầng nghiệp vụ xác thực: bọc {@link ApiService} và thêm việc lưu/xóa phiên.
 *
 * <p>ViewModel chỉ làm việc với lớp này, không gọi {@link ApiService} trực tiếp,
 * để quy tắc "đăng nhập thì lưu token, đăng xuất thì xóa token" nằm ở một chỗ.
 *
 * <pre>
 * AuthRepository.get().login("0901234567", "matkhau")
 *     .andThen(session -&gt; goToHome())
 *     .execute();
 * </pre>
 *
 * <p>Các hàm {@code login}, {@code refresh}, {@code loginWithGoogle},
 * {@code confirmGooglePhoneLink} tự lưu token khi thành công nhờ
 * {@link #persist(ApiCall)}.
 */
public final class AuthRepository {

    private static volatile AuthRepository instanceAuth;

    private final ApiService api;
    private final TokenStore tokenStore;

    public AuthRepository(@NonNull ApiService api, @NonNull TokenStore tokenStore) {
        this.api = api;
        this.tokenStore = tokenStore;
    }

    /**
     * Repository dùng chung cho app. Cần {@link SessionManager} đã được khởi tạo
     * (xảy ra trong {@code StudyYApplication.onCreate()}).
     */
    @NonNull
    public static AuthRepository get() {
        AuthRepository current = instanceAuth;
        if (current == null) {
            synchronized (AuthRepository.class) {
                current = instanceAuth;
                if (current == null) {
                    current = new AuthRepository(ApiClient.get().api(), SessionManager.get());
                    instanceAuth = current;
                }
            }
        }
        return current;
    }

    /** Dùng cho test: thay repository dùng chung. */
    public static void setInstanceForTest(@Nullable AuthRepository repository) {
        instanceAuth = repository;
    }

    // --------------------------------------------------------------- đăng ký

    /**
     * {@code POST /auth/register} — trả về secret TOTP để vẽ QR.
     *
     * <p>{@code email} là **bắt buộc**: từ backend v0.6 nó vừa là định danh
     * đăng nhập thứ hai, vừa để hiển thị. Email không được xác minh bằng OTP.
     */
    @NonNull
    public ApiCall<RegisterResult> register(
            @NonNull String lastName,
            @NonNull String firstName,
            @NonNull String phoneNumber,
            @NonNull String email,
            @NonNull String password,
            @NonNull String confirmPassword,
            boolean acceptedTerms
    ) {
        RegisterBody body = new RegisterBody(
                lastName,
                firstName,
                phoneNumber,
                email,
                password,
                confirmPassword,
                acceptedTerms
        );
        return api.register(body);
    }

    /**
     * {@code POST /auth/totp/confirm} — kích hoạt tài khoản và nhận 10 mã
     * khôi phục (chỉ hiện một lần).
     */
    @NonNull
    public ApiCall<TotpConfirmResult> confirmTotp(@NonNull String phoneNumber, @NonNull String code) {
        return api.confirmTotp(phoneNumber, code);
    }

    /** {@code POST /auth/totp/setup} — cấp lại secret khi chưa kích hoạt. */
    @NonNull
    public ApiCall<TotpSetup> setupTotp(@NonNull String phoneNumber, @NonNull String password) {
        return api.setupTotp(phoneNumber, password);
    }

    // -------------------------------------------------------------- đăng nhập

    /**
     * {@code POST /auth/login} với số điện thoại **hoặc** email.
     *
     * <p>Backend phân giải định danh theo {@link ValidationUtils#isAllDigits}:
     * toàn chữ số là số điện thoại, còn lại là email. Nhờ vậy một màn hình
     * đăng nhập phục vụ cả hai mà người dùng không phải chọn chế độ.
     *
     * <p>Lưu cặp token vào {@link TokenStore} nếu thành công, nên Fragment chỉ
     * cần chuyển màn hình.
     */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull String identifier, @NonNull String password) {
        String trimmed = identifier.trim();
        LoginBody body = ValidationUtils.isAllDigits(trimmed)
                ? LoginBody.byPhone(trimmed, password)
                : LoginBody.byEmail(trimmed, password);
        return persist(api.login(body));
    }

    /**
     * {@code POST /auth/refresh}. Thông thường {@code ApiClient} tự gọi khi gặp
     * 401; hàm này dành cho trường hợp ViewModel muốn chủ động gia hạn.
     */
    @NonNull
    public ApiCall<AuthSession> refresh(@NonNull String refreshToken) {
        return persist(api.refresh(refreshToken));
    }

    /**
     * {@code POST /auth/logout}. Luôn xóa token cục bộ dù server có phản hồi
     * thành công hay không — người dùng bấm "Đăng xuất" thì phải thoát ngay.
     */
    @NonNull
    public ApiCall<Void> logout() {
        String refreshToken = tokenStore.getRefreshToken();
        if (refreshToken == null || refreshToken.isEmpty()) {
            tokenStore.clear();
            return ApiCall.completed(null);
        }
        return api.logout(refreshToken).andThenAlways(() -> tokenStore.clear());
    }

    /** {@code GET /auth/me} — hồ sơ người dùng đang đăng nhập. */
    @NonNull
    public ApiCall<User> me() {
        return api.me().andThen(this::remember);
    }

    // --------------------------------------------------------------- mật khẩu

    /** {@code POST /auth/password/forgot} — luôn thành công, không lộ tài khoản. */
    @NonNull
    public ApiCall<Void> forgotPassword(@NonNull String phoneNumber) {
        return api.forgotPassword(phoneNumber);
    }

    /** {@code POST /auth/password/reset} — đặt lại bằng mã TOTP hoặc mã khôi phục. */
    @NonNull
    public ApiCall<Void> resetPassword(
            @NonNull String phoneNumber,
            @NonNull String code,
            @NonNull String newPassword,
            @NonNull String confirmPassword
    ) {
        return api.resetPassword(phoneNumber, code, newPassword, confirmPassword);
    }

    /**
     * {@code POST /auth/password/change}. Backend thu hồi **mọi phiên**, nên
     * phải xóa token cục bộ sau khi thành công.
     */
    @NonNull
    public ApiCall<Void> changePassword(
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String currentPassword,
            @Nullable String totpCode
    ) {
        return api.changePassword(newPassword, confirmPassword, currentPassword, totpCode)
                .andThen(ignored -> tokenStore.clear());
    }

    // ----------------------------------------------------------------- google

    /**
     * {@code POST /auth/oauth/google}. Tự lưu token khi tài khoản đã hoàn tất.
     * Khi {@code onboardingRequired = true} thì không có token để lưu — app
     * phải đi tiếp theo {@code nextStep}.
     */
    @NonNull
    public ApiCall<GoogleLoginResult> loginWithGoogle(@NonNull String idToken) {
        return api.loginWithGoogle(idToken)
                .andThen(result -> {
                    if (result != null && result.hasSession()) {
                        tokenStore.saveSession(result.getSession());
                    }
                });
    }

    /** {@code POST /auth/oauth/google/phone} — gắn số điện thoại, nhận QR. */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> linkGooglePhone(
            @NonNull String linkToken,
            @NonNull String phoneNumber,
            @Nullable String lastName,
            @Nullable String firstName
    ) {
        return api.linkGooglePhone(linkToken, phoneNumber, lastName, firstName);
    }

    /** {@code POST /auth/oauth/google/phone/resume} — lấy lại QR. */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> resumeGooglePhoneLink(@NonNull String linkToken) {
        return api.resumeGooglePhoneLink(linkToken);
    }

    /**
     * {@code POST /auth/oauth/google/phone/confirm} — kích hoạt tài khoản Google
     * và lưu phiên đăng nhập thật.
     */
    @NonNull
    public ApiCall<GoogleRegisterResult> confirmGooglePhoneLink(
            @NonNull String linkToken,
            @NonNull String code
    ) {
        return api.confirmGooglePhoneLink(linkToken, code)
                .andThen(result -> {
                    if (result != null && result.hasSession()) {
                        tokenStore.saveSession(result.getSession());
                    }
                });
    }

    // ---------------------------------------------------------------- passkey

    /** {@code POST /auth/passkeys/login/options} - xin challenge đăng nhập. */
    @NonNull
    public ApiCall<PasskeyOptions> passkeyLoginOptions() {
        return api.passkeyLoginOptions();
    }

    /** {@code POST /auth/passkeys/login/finish} - tự lưu token khi thành công. */
    @NonNull
    public ApiCall<AuthSession> passkeyLoginFinish(
            @NonNull String requestId,
            @NonNull String credentialJson
    ) {
        return persist(api.passkeyLoginFinish(requestId, credentialJson));
    }

    /** {@code POST /auth/passkeys/register/options} - người dùng phải đăng nhập. */
    @NonNull
    public ApiCall<PasskeyOptions> passkeyRegisterOptions() {
        return api.passkeyRegisterOptions();
    }

    /** {@code POST /auth/passkeys/register/finish} - lưu mã khóa vừa tạo. */
    @NonNull
    public ApiCall<PasskeyInfo> passkeyRegisterFinish(
            @NonNull String requestId,
            @NonNull String credentialJson,
            @Nullable String name
    ) {
        return api.passkeyRegisterFinish(requestId, credentialJson, name);
    }

    // ------------------------------------------------------------- tài khoản

    /**
     * {@code PUT /users/me} — sửa họ và tên.
     *
     * <p>Trả về hồ sơ đầy đủ sau khi lưu, nên UI cập nhật thẳng từ kết quả này
     * thay vì giữ giá trị vừa gõ trên màn hình (server đã trim và gộp khoảng
     * trắng, nên hai giá trị có thể khác nhau).
     */
    @NonNull
    public ApiCall<User> updateProfile(@NonNull String lastName, @NonNull String firstName) {
        return api.updateProfile(lastName, firstName).andThen(this::remember);
    }

    /** {@code PUT /users/me/avatar} — đặt ảnh đại diện (JPEG đã nén). */
    @NonNull
    public ApiCall<User> uploadAvatar(@NonNull byte[] jpeg) {
        return api.putAvatar(jpeg).andThen(this::remember);
    }

    /** {@code DELETE /users/me/avatar} — bỏ ảnh tải lên, quay về chữ cái đầu. */
    @NonNull
    public ApiCall<User> deleteAvatar() {
        return api.deleteAvatar().andThen(this::remember);
    }

    /** {@code PUT /users/me/phone} — đổi số điện thoại, cần mã TOTP hiện tại. */
    @NonNull
    public ApiCall<User> changePhone(@NonNull String newPhone, @NonNull String code) {
        return api.changePhone(newPhone, code).andThen(ignored -> tokenStore.clear());
    }

    /** {@code POST /users/me/google} — liên kết Google, không đổi được sau đó. */
    @NonNull
    public ApiCall<User> linkGoogle(@NonNull String idToken) {
        return api.linkGoogle(idToken).andThen(this::remember);
    }

    /** {@code DELETE /users/me} — xóa tài khoản và xóa phiên cục bộ. */
    @NonNull
    public ApiCall<Void> deleteAccount(@Nullable String password) {
        return api.deleteAccount(password).andThen(ignored -> tokenStore.clear());
    }

    /** {@code GET /health}. */
    @NonNull
    public ApiCall<Map<String, Object>> health() {
        return api.health();
    }

    // --------------------------------------------------------------- trạng thái

    public boolean isLoggedIn() {
        return tokenStore.isLoggedIn();
    }

    public boolean canRefresh() {
        return tokenStore.getRefreshToken() != null;
    }

    /** Xóa phiên ngay lập tức, không gọi server. Dùng khi token bị từ chối. */
    public void clearSession() {
        tokenStore.clear();
    }

    // ----------------------------------------------------------------- helper

    /**
     * Ghi nhớ tên hiển thị + chữ viết tắt để avatar ở header mỗi tab hiện đúng
     * mà không phải gọi lại API.
     *
     * <p>Chỉ {@link SessionManager} mới có chỗ lưu (interface {@link TokenStore}
     * cố ý chỉ quản lý token), nên ở đây phải kiểm tra kiểu trước khi ghi.
     */
    private void remember(@Nullable User user) {

        if (user == null || !(tokenStore instanceof SessionManager)) {
            return;
        }

        SessionManager session = (SessionManager) tokenStore;

        session.saveUserId(user.getId());
        session.saveUserIdentity(user.getDisplayName(), user.getInitials());
        session.saveUserAvatarVersion(user.getAvatarVersion());
    }

    /** Lưu token của kết quả {@link AuthSession} khi gọi thành công. */
    @NonNull
    private ApiCall<AuthSession> persist(@NonNull ApiCall<AuthSession> call) {
        return call.andThen(session -> {
            if (session != null && !session.isEmpty()) {
                tokenStore.saveSession(session);
                com.doan.studyy.features.notifications.tracking.DeviceRegistrar.register();
            }
        });
    }
}