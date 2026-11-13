package com.doan.studyy.features.auth.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.base.BaseViewModel;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.repository.AuthRepository;
import com.doan.studyy.features.auth.data.PendingVerification;

/**
 * Xac minh so dien thoai ngay sau khi dang ky.
 *
 * <h3>Vi sao phai co buoc nay</h3>
 * <p>{@code POST /auth/register} luu tai khoan voi {@code phone_verified = false}.
 * Backend chi bat co nay khi xac nhan duoc ma TOTP dau tien
 * ({@code POST /auth/totp/confirm}), va {@code POST /auth/login} tra 403
 * "Số điện thoại chưa được xác minh" truoc do. Nghia la dang ky xong ma bo qua
 * man hinh nay thi tai khoan khong dung duoc.
 *
 * <p>Hai buoc trong mot ViewModel:
 * <ol>
 *   <li>{@link #confirm(String)} — gui ma 6 so, backend bat
 *       {@code phone_verified}.</li>
 *   <li>{@link #loginAfterConfirm(String)} — dang nhap de lay phien, vi endpoint
 *       confirm khong tra token.</li>
 * </ol>
 */
public class VerifyPhoneViewModel extends BaseViewModel {

    private final MutableLiveData<Resource<TotpSetup>> resendState = new MutableLiveData<>();
    private final MutableLiveData<Resource<TotpConfirmResult>> confirmState = new MutableLiveData<>();
    private final MutableLiveData<Resource<AuthSession>> loginState = new MutableLiveData<>();

    @NonNull
    public LiveData<Resource<TotpSetup>> getResendState() {
        return resendState;
    }

    @NonNull
    public LiveData<Resource<TotpConfirmResult>> getConfirmState() {
        return confirmState;
    }

    @NonNull
    public LiveData<Resource<AuthSession>> getLoginState() {
        return loginState;
    }

    /** Man hinh co du du lieu de ve QR khong (secret + URI). */
    public static boolean hasTotp(@Nullable PendingVerification.Entry entry) {
        return entry != null
                && entry.getSecret() != null && !entry.getSecret().isEmpty()
                && entry.getOtpauthUri() != null && !entry.getOtpauthUri().isEmpty();
    }

    /** True khi ma gom dung 6 chu so — backend tu choi moi do dai khac. */
    public static boolean isValidCode(@Nullable String code) {
        return code != null && code.matches("\\d{6}");
    }

    /** Gui ma 6 so. Thanh cong thi tai khoan da kich hoat. */
    public void confirm(@NonNull String phoneNumber, @NonNull String code) {
        execute(AuthRepository.get().confirmTotp(phoneNumber, code), confirmState);
    }

    /**
     * Dang nhap sau khi xac minh xong, de lay access token.
     *
     * <p>Mat khau lay tu {@link PendingVerification} chu khong tu Bundle: khong
     * ghi mat khau xuong saved state cua Fragment.
     *
     * @return true neu da co du lieu de goi; false thi Fragment phai bao nguoi
     *         dung dang nhap lai
     */
    public boolean loginAfterConfirm() {

        PendingVerification.Entry entry = PendingVerification.get();

        if (entry == null) {
            return false;
        }

        ApiCall<AuthSession> call = AuthRepository.get()
                .login(entry.getPhoneNumber(), entry.getPassword());

        execute(call, loginState);
        return true;
    }

    /** Xin secret moi (QR cu bi mat hoac nguoi dung loi giua buoc). */
    public void resend() {

        PendingVerification.Entry entry = PendingVerification.get();

        if (entry == null) {
            return;
        }

        execute(
                AuthRepository.get().setupTotp(
                        entry.getPhoneNumber(),
                        entry.getPassword()
                ),
                resendState
        );
    }

    /** Ghi secret moi vao bo nho tam sau khi xin lai thanh cong. */
    public void rememberNewSecret(@Nullable TotpSetup setup) {

        PendingVerification.Entry entry = PendingVerification.get();

        if (entry == null || setup == null) {
            return;
        }

        PendingVerification.put(
                entry.withSecret(setup.getSecret(), setup.getOtpauthUri())
        );
    }
}
