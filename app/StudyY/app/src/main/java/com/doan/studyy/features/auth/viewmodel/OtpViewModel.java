package com.doan.studyy.features.auth.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.utils.ValidationUtils;

import com.doan.studyy.features.auth.data.OtpRepository;

public class OtpViewModel extends AuthViewModel {

    private final OtpRepository otpRepository = new OtpRepository();

    // LiveData cho luồng Quên mật khẩu (gửi OTP + mật khẩu mới)
    private final MutableLiveData<Resource<Void>> resetPasswordState = new MutableLiveData<>();

    public LiveData<Resource<Void>> getResetPasswordState() {
        return resetPasswordState;
    }

    // Kiểm tra mã OTP có đủ 6 chữ số không
    public boolean isValidOtp(String otp) {
        return otp != null && otp.trim().length() == 6 && ValidationUtils.isAllDigits(otp.trim());
    }

    // Kiểm tra mật khẩu mới và xác nhận mật khẩu có khớp nhau không
    public boolean checkPasswordMatch(String newPassword, String confirmPassword) {
        return ValidationUtils.isPasswordMatching(newPassword, confirmPassword);
    }

    // Call: Đặt lại mật khẩu bằng mã OTP + mật khẩu mới (dùng cho màn Quên mật khẩu)
    public void resetPassword(String phoneNumber, String otp, String newPassword, String confirmPassword) {
        if (!isValidOtp(otp)) {
            return;
        }
        if (!checkPasswordMatch(newPassword, confirmPassword)) {
            return;
        }
        execute(
                otpRepository.resetPassword(phoneNumber.trim(), otp.trim(), newPassword, confirmPassword),
                resetPasswordState
        );
    }
}
