package com.doan.studyy.features.auth.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.data.model.TotpConfirmResult;
import com.doan.studyy.data.model.TotpSetup;
import com.doan.studyy.data.repository.AuthRepository;

public class RegisterRepository extends BaseRepository {

    public RegisterRepository() {
        super();
    }

    /**
     * Gửi thông tin đăng ký lên server (POST /auth/register).
     * Trả về kết quả chứa secret TOTP (để vẽ mã QR).
     *
     * <p>{@code email} là bắt buộc: backend v0.6 dùng email làm định danh
     * đăng nhập thứ hai và trả 400 nếu thiếu.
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
        return AuthRepository.get().register(
                lastName,
                firstName,
                phoneNumber,
                email,
                password,
                confirmPassword,
                acceptedTerms
        );
    }

    /**
     * Xác nhận mã OTP kích hoạt tài khoản lần đầu (POST /auth/totp/confirm).
     * Gọi sau bước register thành công.
     */
    @NonNull
    public ApiCall<TotpConfirmResult> confirmTotp(@NonNull String phoneNumber, @NonNull String code) {
        return AuthRepository.get().confirmTotp(phoneNumber, code);
    }

    /**
     * Gửi lại mã để lấy secret thiết lập OTP (POST /auth/totp/setup).
     * Dùng khi tài khoản đăng ký rồi nhưng chưa xác nhận kích hoạt.
     */
    @NonNull
    public ApiCall<TotpSetup> setupTotp(@NonNull String phoneNumber, @NonNull String password) {
        return AuthRepository.get().setupTotp(phoneNumber, password);
    }
}
