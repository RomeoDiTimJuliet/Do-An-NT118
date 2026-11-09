package com.doan.studyy.features.auth.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;


public class OtpRepository extends BaseRepository {
    public OtpRepository() {
        super();
    }

    /**
     * Gửi mã OTP và mật khẩu mới lên server để đặt lại mật khẩu (Quên mật khẩu)
     */
    @NonNull
    public ApiCall<Void> resetPassword(
            @NonNull String phoneNumber,
            @NonNull String code,
            @NonNull String newPassword,
            @NonNull String confirmPassword
    ) {
        return com.doan.studyy.data.repository.AuthRepository.get()
                .resetPassword(phoneNumber, code, newPassword, confirmPassword);
    }
}
