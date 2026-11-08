package com.doan.studyy.core.network;

import androidx.annotation.NonNull;

import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.GoogleRegisterResult;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.model.User;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Danh sach 16 endpoint cong khai cua backend StudyY.
 *
 * <p>Moi phuong thuc chi **tao** {@link ApiCall}, khong gui gi di. Viec chay
 * nam o {@code BaseViewModel#execute(...)}, nho vay ViewModel huy duoc request
 * khi man hinh dong.
 *
 * <p>Tai lieu day du: {@code docs/API.md} cua repository.
 */
public final class ApiService {

    private static final ApiService INSTANCE = new ApiService();

    /** Dung chung mot instance vi class khong giu trang thai. */
    @NonNull
    public static ApiService get() {
        return INSTANCE;
    }

    // ------------------------------------------------------------- dang ky

    /**
     * {@code POST /auth/register} — tao tai khoan, nhan secret TOTP de ve QR.
     *
     * <p>Tai khoan chua kich hoat; phai goi {@link #confirmTotp} truoc khi
     * dang nhap duoc.
     */
    @NonNull
    public ApiCall<RegisterResult> register(
            @NonNull String lastName,
            @NonNull String firstName,
            @NonNull String phoneNumber,
            @NonNull String password,
            @NonNull String confirmPassword,
            boolean acceptedTerms
    ) {
        JSONObject body = new JSONObject();
        try {
            body.put("lastName", lastName);
            body.put("firstName", firstName);
            body.put("phoneNumber", phoneNumber);
            body.put("password", password);
            body.put("confirmPassword", confirmPassword);
            body.put("acceptedTerms", acceptedTerms);
        } catch (JSONException ignored) {
            // Chi xay ra khi key la null — khong the voi cac tham so @NonNull.
        }
        return new ApiCall<>("POST", Constants.PATH_REGISTER, body, RegisterResult::fromJson, false);
    }

    /**
     * {@code POST /auth/totp/setup} — cap lai secret TOTP khi tai khoan chua
     * kich hoat (nguoi dung da dang ky nhung chua quet QR kip).
     */
    @NonNull
    public ApiCall<TotpSetup> setupTotp(@NonNull String phoneNumber, @NonNull String password) {
        JSONObject body = new JSONObject();
        try {
            body.put("phoneNumber", phoneNumber);
            body.put("password", password);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_TOTP_SETUP, body, TotpSetup::fromJson, false);
    }

    /**
     * {@code POST /auth/totp/confirm} — kich hoat tai khoan bang ma 6 so.
     *
     * <p>Ket qua chua 10 ma khoi phuc chi hien **mot lan**.
     */
    @NonNull
    public ApiCall<TotpConfirmResult> confirmTotp(@NonNull String phoneNumber, @NonNull String code) {
        JSONObject body = new JSONObject();
        try {
            body.put("phoneNumber", phoneNumber);
            body.put("code", code);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_TOTP_CONFIRM, body, TotpConfirmResult::fromJson, false);
    }

    // ------------------------------------------------------------- dang nhap

    /**
     * {@code POST /auth/login} — so dien thoai + mat khau, khong co buoc 2FA.
     *
     * <p>Sai thong tin: 401. Chua xac minh so: 403 (phai goi
     * {@link #confirmTotp}). Bi khoa: 403.
     */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull String phoneNumber, @NonNull String password) {
        JSONObject body = new JSONObject();
        try {
            body.put("phoneNumber", phoneNumber);
            body.put("password", password);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_LOGIN, body, AuthSession::fromJson, false);
    }

    /**
     * {@code POST /auth/refresh} — doi refresh token lay cap moi.
     *
     * <p>Thong thuong {@link ApiClient} tu goi endpoint nay khi gap 401, nen
     * ViewModel hiem khi phai goi truc tiep.
     */
    @NonNull
    public ApiCall<AuthSession> refresh(@NonNull String refreshToken) {
        JSONObject body = new JSONObject();
        try {
            body.put("refreshToken", refreshToken);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_REFRESH, body, AuthSession::fromJson, false);
    }

    /**
     * {@code POST /auth/logout} — thu hoi refresh token tren server.
     *
     * <p>Endpoint nay nam trong danh sach {@code permitAll} cua backend va
     * {@code JwtAuthenticationFilter} bo qua no, nen khong gan Bearer: phien
     * duoc xac dinh bang chinh {@code refreshToken} trong body. Nho vay dang
     * xuat van chay duoc khi access token da het han.
     */
    @NonNull
    public ApiCall<Void> logout(@NonNull String refreshToken) {
        JSONObject body = new JSONObject();
        try {
            body.put("refreshToken", refreshToken);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_LOGOUT, body, null, false);
    }

    /** {@code GET /auth/me} — ho so nguoi dung dang dang nhap. */
    @NonNull
    public ApiCall<User> me() {
        return new ApiCall<>("GET", Constants.PATH_ME, null, User::fromJson, true);
    }

    // ---------------------------------------------------------------- mat khau

    /**
     * {@code POST /auth/password/forgot} — buoc 1 quen mat khau.
     *
     * <p>Backend luon tra 200 du so dien thoai co ton tai hay khong, de khong
     * lo thong tin. App chi can chuyen sang man hinh nhap ma.
     */
    @NonNull
    public ApiCall<Void> forgotPassword(@NonNull String phoneNumber) {
        JSONObject body = new JSONObject();
        try {
            body.put("phoneNumber", phoneNumber);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_PASSWORD_FORGOT, body, null, false);
    }

    /**
     * {@code POST /auth/password/reset} — dat mat khau moi.
     *
     * @param code ma 6 so trong Google Authenticator **hoac** mot ma khoi phuc
     *             ({@code XXXXX-XXXXX})
     */
    @NonNull
    public ApiCall<Void> resetPassword(
            @NonNull String phoneNumber,
            @NonNull String code,
            @NonNull String newPassword,
            @NonNull String confirmPassword
    ) {
        JSONObject body = new JSONObject();
        try {
            body.put("phoneNumber", phoneNumber);
            body.put("code", code);
            body.put("newPassword", newPassword);
            body.put("confirmPassword", confirmPassword);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_PASSWORD_RESET, body, null, false);
    }

    /**
     * {@code POST /auth/password/change} — doi mat khau khi da dang nhap.
     *
     * <p>Sau khi thanh cong **moi phien bi thu hoi** → app phai xoa token va
     * dua nguoi dung ve man hinh dang nhap.
     *
     * @param currentPassword bo trong ({@code null}) voi tai khoan Google chua
     *                        dat mat khau — do la lan dat dau tien
     */
    @NonNull
    public ApiCall<Void> changePassword(
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @androidx.annotation.Nullable String currentPassword
    ) {
        JSONObject body = new JSONObject();
        try {
            if (currentPassword != null && !currentPassword.isEmpty()) {
                body.put("currentPassword", currentPassword);
            }
            body.put("newPassword", newPassword);
            body.put("confirmPassword", confirmPassword);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_PASSWORD_CHANGE, body, null, true);
    }

    // ----------------------------------------------------------------- google

    /**
     * {@code POST /auth/oauth/google} — doi Google ID token thanh phien StudyY.
     *
     * <p>Ket qua co the la dang nhap thanh cong, hoac yeu cau hoan tat dang ky
     * (lien ket so dien thoai → quet QR).
     */
    @NonNull
    public ApiCall<GoogleLoginResult> loginWithGoogle(@NonNull String idToken) {
        JSONObject body = new JSONObject();
        try {
            body.put("idToken", idToken);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_GOOGLE_LOGIN, body, GoogleLoginResult::fromJson, false);
    }

    /**
     * {@code POST /auth/oauth/google/phone} — gan so dien thoai cho tai khoan
     * Google moi. Tra ve secret de ve QR.
     */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> linkGooglePhone(
            @NonNull String linkToken,
            @NonNull String phoneNumber,
            @androidx.annotation.Nullable String lastName,
            @androidx.annotation.Nullable String firstName
    ) {
        JSONObject body = new JSONObject();
        try {
            body.put("linkToken", linkToken);
            body.put("phoneNumber", phoneNumber);
            if (lastName != null && !lastName.isEmpty()) {
                body.put("lastName", lastName);
            }
            if (firstName != null && !firstName.isEmpty()) {
                body.put("firstName", firstName);
            }
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_GOOGLE_PHONE, body, GooglePhoneLinkResult::fromJson, false);
    }

    /**
     * {@code POST /auth/oauth/google/phone/resume} — lay lai QR khi nguoi dung
     * thoat giua luc quet ma, khong phai nhap lai so dien thoai.
     */
    @NonNull
    public ApiCall<GooglePhoneLinkResult> resumeGooglePhoneLink(@NonNull String linkToken) {
        JSONObject body = new JSONObject();
        try {
            body.put("linkToken", linkToken);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_GOOGLE_PHONE_RESUME, body, GooglePhoneLinkResult::fromJson, false);
    }

    /**
     * {@code POST /auth/oauth/google/phone/confirm} — xac nhan ma 6 so, nhan
     * phien dang nhap that va 10 ma khoi phuc.
     */
    @NonNull
    public ApiCall<GoogleRegisterResult> confirmGooglePhoneLink(
            @NonNull String linkToken,
            @NonNull String code
    ) {
        JSONObject body = new JSONObject();
        try {
            body.put("linkToken", linkToken);
            body.put("code", code);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("POST", Constants.PATH_GOOGLE_PHONE_CONFIRM, body, GoogleRegisterResult::fromJson, false);
    }

    // ------------------------------------------------------------- tai khoan

    /**
     * {@code DELETE /users/me} — xoa vinh vien tai khoan.
     *
     * @param password mat khau xac nhan; bo trong voi tai khoan Google chua
     *                 dat mat khau
     */
    @NonNull
    public ApiCall<Void> deleteAccount(@androidx.annotation.Nullable String password) {
        JSONObject body = new JSONObject();
        try {
            body.put("password", password == null ? "" : password);
        } catch (JSONException ignored) {
        }
        return new ApiCall<>("DELETE", Constants.PATH_USERS_ME, body, null, true);
    }

    /** {@code GET /health} — kiem tra API con song. */
    @NonNull
    public ApiCall<JSONObject> health() {
        return new ApiCall<>("GET", Constants.PATH_HEALTH, null, data -> data, false);
    }
}
