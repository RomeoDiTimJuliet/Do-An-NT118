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
 * Dieu khien luong dang nhap Google gom 3 buoc.
 *
 * <pre>
 *  1. POST /auth/oauth/google              -> co phien? xong : linkToken + nextStep
 *  2. POST /auth/oauth/google/phone        -> gan so, nhan QR TOTP
 *  3. POST /auth/oauth/google/phone/confirm -> co phien that
 * </pre>
 *
 * <p>Tai khoan Google **moi** luon phai qua du 3 buoc: backend bat buoc co so
 * dien thoai va TOTP da kich hoat truoc khi cap phien. Tai khoan da hoan tat
 * thi buoc 1 tra phien ngay va khong vao man hinh nay.
 */
public class GoogleOnboardingViewModel extends BaseViewModel {

    /** Buoc hien tai cua man hinh. */
    public enum Step {
        /** Dang cho ket qua buoc 1. */
        LOADING,
        /** Nhap so dien thoai. */
        PHONE,
        /** Quet QR + nhap ma 6 so. */
        TOTP,
        /** Xong, da co phien. */
        DONE
    }

    private final MutableLiveData<Step> step = new MutableLiveData<>(Step.LOADING);

    private final MutableLiveData<Resource<GoogleLoginResult>> loginState = new MutableLiveData<>();
    private final MutableLiveData<Resource<GooglePhoneLinkResult>> phoneState = new MutableLiveData<>();
    private final MutableLiveData<Resource<GoogleRegisterResult>> confirmState =
            new MutableLiveData<>();

    /** linkToken tu buoc 1 hoac 2; giu lai de goi confirm. */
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
     * Buoc 1 — doi Google ID token thanh phien (tai khoan cu) hoac linkToken.
     *
     * <p>Ket qua nam o {@link #getLoginState()}; Fragment quyet dinh chuyen buoc
     * dua vao {@code hasSession()} / {@code needsPhoneLink()}.
     */
    public void loginWithGoogle(@NonNull String idToken) {
        step.setValue(Step.LOADING);
        execute(AuthRepository.get().loginWithGoogle(idToken), loginState);
    }

    /** Ghi nho linkToken va buoc tiep theo, goi tu Fragment khi buoc 1 xong. */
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
     * Buoc 2 — gan so dien thoai, nhan QR.
     *
     * @param lastName  ten dem lay tu Google, co the null
     * @param firstName ten lay tu Google, co the null
     */
    public void linkPhone(
            @NonNull String phoneNumber,
            @Nullable String lastName,
            @Nullable String firstName
    ) {

        if (linkToken == null || linkToken.isEmpty()) {
            // Khong con phien lien ket (da het han 15 phut). Quay lai buoc 1
            // bang cach bao Fragment dang nhap Google lai.
            step.setValue(Step.LOADING);
            return;
        }

        execute(
                AuthRepository.get().linkGooglePhone(linkToken, phoneNumber, lastName, firstName),
                phoneState
        );
    }

    /** Sau khi buoc 2 xong: da co QR, chuyen sang buoc 3. */
    public void showTotpStep() {
        step.setValue(Step.TOTP);
    }

    /** Lay lai QR khi linkToken con hieu luc (vi du xoay man hinh). */
    public void resumeTotp() {

        if (linkToken == null || linkToken.isEmpty()) {
            return;
        }

        execute(AuthRepository.get().resumeGooglePhoneLink(linkToken), phoneState);
    }

    /** Buoc 3 — xac nhan ma 6 so, nhan phien that. */
    public void confirmCode(@NonNull String code) {

        if (linkToken == null || linkToken.isEmpty()) {
            return;
        }

        execute(AuthRepository.get().confirmGooglePhoneLink(linkToken, code), confirmState);
    }

    /** Da co phien sau buoc 3. */
    public void markDone() {
        step.setValue(Step.DONE);
    }
}