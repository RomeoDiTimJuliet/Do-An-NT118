package com.doan.studyy.features.auth.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.base.BaseViewModel;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.GooglePhoneLinkResult;
import com.doan.studyy.data.model.GoogleRegisterResult;
import com.doan.studyy.data.repository.AuthRepository;

/**
 * Điều khiển luồng đăng nhập Google gồm 3 bước.
 *
 * <pre>
 *  1. POST /auth/oauth/google              -> có phiên? xong : linkToken + nextStep
 *  2. POST /auth/oauth/google/phone        -> gắn số, nhận QR TOTP
 *  3. POST /auth/oauth/google/phone/confirm -> có phiên thật
 * </pre>
 *
 * <p>Tài khoản Google <strong>mới</strong> luôn phải qua đủ 3 bước: backend bắt buộc có số
 * điện thoại và TOTP đã kích hoạt trước khi cấp phiên. Tài khoản đã hoàn tất
 * thì bước 1 trả phiên ngay và không vào màn hình này.
 */
public class GoogleOnboardingViewModel extends BaseViewModel {

    /** Bước hiện tại của màn hình. */
    public enum Step {
        /** Đang chờ kết quả bước 1. */
        LOADING,
        /** Nhập số điện thoại. */
        PHONE,
        /** Quét QR + nhập mã 6 số. */
        TOTP,
        /** Xong, đã có phiên. */
        DONE
    }

    private final MutableLiveData<Step> step = new MutableLiveData<>(Step.LOADING);

    private final MutableLiveData<Resource<GoogleLoginResult>> loginState = new MutableLiveData<>();
    private final MutableLiveData<Resource<GooglePhoneLinkResult>> phoneState = new MutableLiveData<>();
    private final MutableLiveData<Resource<GoogleRegisterResult>> confirmState =
            new MutableLiveData<>();

    /** linkToken từ bước 1 hoặc 2; giữ lại để gọi confirm. */
    @Nullable
    private String linkToken;

    @NonNull
    public LiveData<Step> getStep() {
        return step;
    }

    @NonNull
    public LiveData<Resource<GoogleLoginResult>> getLoginState() {
        return loginState;
    }

    @NonNull
    public LiveData<Resource<GooglePhoneLinkResult>> getPhoneState() {
        return phoneState;
    }

    @NonNull
    public LiveData<Resource<GoogleRegisterResult>> getConfirmState() {
        return confirmState;
    }

    @Nullable
    public String getLinkToken() {
        return linkToken;
    }

    /**
     * Bước 1 — đổi Google ID token thành phiên (tài khoản cũ) hoặc linkToken.
     *
     * <p>Kết quả nằm ở {@link #getLoginState()}; Fragment quyết định chuyển bước
     * dựa vào {@code hasSession()} / {@code needsPhoneLink()}.
     */
    public void loginWithGoogle(@NonNull String idToken) {
        step.setValue(Step.LOADING);
        execute(AuthRepository.get().loginWithGoogle(idToken), loginState);
    }

    /** Ghi nhớ linkToken và bước tiếp theo, gọi từ Fragment khi bước 1 xong. */
    public void applyLoginResult(@NonNull GoogleLoginResult result) {

        if (result.hasSession()) {
            linkToken = null;
            step.setValue(Step.DONE);
            return;
        }

        linkToken = result.getLinkToken();

        step.setValue(result.needsPhoneLink() ? Step.PHONE : Step.TOTP);
    }

    /**
     * Bước 2 — gắn số điện thoại, nhận QR.
     *
     * @param lastName  tên đệm lấy từ Google, có thể null
     * @param firstName tên lấy từ Google, có thể null
     */
    public void linkPhone(
            @NonNull String phoneNumber,
            @Nullable String lastName,
            @Nullable String firstName
    ) {

        if (linkToken == null || linkToken.isEmpty()) {
            // Không còn phiên liên kết (đã hết hạn 15 phút). Quay lại bước 1
            // bằng cách báo Fragment đăng nhập Google lại.
            step.setValue(Step.LOADING);
            return;
        }

        execute(
                AuthRepository.get().linkGooglePhone(linkToken, phoneNumber, lastName, firstName),
                phoneState
        );
    }

    /** Sau khi bước 2 xong: đã có QR, chuyển sang bước 3. */
    public void showTotpStep() {
        step.setValue(Step.TOTP);
    }

    /** Lấy lại QR khi linkToken còn hiệu lực (ví dụ xoay màn hình). */
    public void resumeTotp() {

        if (linkToken == null || linkToken.isEmpty()) {
            return;
        }

        execute(AuthRepository.get().resumeGooglePhoneLink(linkToken), phoneState);
    }

    /** Bước 3 — xác nhận mã 6 số, nhận phiên thật. */
    public void confirmCode(@NonNull String code) {

        if (linkToken == null || linkToken.isEmpty()) {
            return;
        }

        execute(AuthRepository.get().confirmGooglePhoneLink(linkToken, code), confirmState);
    }

    /** Đã có phiên sau bước 3. */
    public void markDone() {
        step.setValue(Step.DONE);
    }
}