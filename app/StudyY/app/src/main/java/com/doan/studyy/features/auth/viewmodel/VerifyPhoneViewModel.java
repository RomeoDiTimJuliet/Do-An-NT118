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
 * Xác minh số điện thoại ngay sau khi đăng ký.
 *
 * <h2>Vì sao phải có bước này</h2>
 * <p>{@code POST /auth/register} lưu tài khoản với {@code phone_verified = false}.
 * Backend chỉ bật cờ này khi xác nhận được mã TOTP đầu tiên
 * ({@code POST /auth/totp/confirm}), và {@code POST /auth/login} trả 403
 * "Số điện thoại chưa được xác minh" trước đó. Nghĩa là đăng ký xong mà bỏ qua
 * màn hình này thì tài khoản không dùng được.
 *
 * <p>Hai bước trong một ViewModel:
 * <ol>
 *   <li>{@link #confirm(String, String)} — gửi mã 6 số, backend bật
 *       {@code phone_verified}.</li>
 *   <li>{@link #loginAfterConfirm()} — đăng nhập để lấy phiên, vì endpoint
 *       confirm không trả token.</li>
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

    /** Màn hình có đủ dữ liệu để vẽ QR không (secret + URI). */
    public static boolean hasTotp(@Nullable PendingVerification.Entry entry) {
        return entry != null
                && entry.getSecret() != null && !entry.getSecret().isEmpty()
                && entry.getOtpauthUri() != null && !entry.getOtpauthUri().isEmpty();
    }

    /** True khi mã gồm đúng 6 chữ số — backend từ chối mọi độ dài khác. */
    public static boolean isValidCode(@Nullable String code) {
        return code != null && code.matches("\\d{6}");
    }

    /** Gửi mã 6 số. Thành công thì tài khoản đã kích hoạt. */
    public void confirm(@NonNull String phoneNumber, @NonNull String code) {
        execute(AuthRepository.get().confirmTotp(phoneNumber, code), confirmState);
    }

    /**
     * Đăng nhập sau khi xác minh xong, để lấy access token.
     *
     * <p>Mật khẩu lấy từ {@link PendingVerification} chứ không từ Bundle: không
     * ghi mật khẩu xuống saved state của Fragment.
     *
     * @return true nếu đã có dữ liệu để gọi; false thì Fragment phải báo người
     *         dùng đăng nhập lại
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

    /** Xin secret mới (QR cũ bị mất hoặc người dùng lỗi giữa bước). */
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

    /** Ghi secret mới vào bộ nhớ tạm sau khi xin lại thành công. */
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
