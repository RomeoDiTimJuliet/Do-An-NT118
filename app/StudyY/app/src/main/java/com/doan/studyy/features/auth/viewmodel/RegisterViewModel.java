package com.doan.studyy.features.auth.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.utils.ValidationUtils;
import com.doan.studyy.data.model.RegisterResult;
import com.doan.studyy.features.auth.data.RegisterRepository;

// ViewModel xử lý kiểm tra định dạng và gửi dữ liệu đăng ký tài khoản
public class RegisterViewModel extends AuthViewModel {

    private final RegisterRepository registerRepository = new RegisterRepository();

    private final MutableLiveData<Boolean> emailFormatValid = new MutableLiveData<>();
    private final MutableLiveData<Boolean> phoneFormatValid = new MutableLiveData<>();

    // LiveData lắng nghe trạng thái call API đăng ký
    private final MutableLiveData<Resource<RegisterResult>> registerState = new MutableLiveData<>();

    // Lấy trạng thái hợp lệ của định dạng email
    public LiveData<Boolean> getEmailFormatValid() {
        return emailFormatValid;
    }

    // Lấy trạng thái hợp lệ của định dạng số điện thoại
    public LiveData<Boolean> getPhoneFormatValid() {
        return phoneFormatValid;
    }

    // Lấy kết quả gọi API Đăng ký
    public LiveData<Resource<RegisterResult>> getRegisterState() {
        return registerState;
    }

    /**
     * Kiểm tra định dạng email hợp lệ.
     *
     * <p>Backend dùng {@code @Email} của Jakarta nên chấp nhận mọi tên miền,
     * không riêng {@code gmail.com}. Chặn ở client theo {@code @gmail.com}
     * sẽ khiến người dùng có email công ty không đăng ký được.
     */
    public boolean checkEmailFormat(String email) {
        boolean isValid = email != null && ValidationUtils.isValidEmail(email.trim());
        emailFormatValid.setValue(isValid);
        return isValid;
    }

    /** Giữ lại tên cũ cho code chưa đổi; hành vi giống {@link #checkEmailFormat}. */
    @Deprecated
    public boolean checkGmailFormat(String email) {
        return checkEmailFormat(email);
    }

    // Kiểm tra định dạng số điện thoại Việt Nam hợp lệ
    public boolean checkPhoneFormat(String phone) {
        boolean isValid = phone != null && ValidationUtils.isValidVietnamesePhoneNumber(phone.trim());
        phoneFormatValid.setValue(isValid);
        return isValid;
    }

    // Kiểm tra thông tin và gửi dữ liệu đăng ký tài khoản (Gọi API)
    public void register(
            String lastName,
            String firstName,
            String email,
            String phone,
            String password,
            String confirmPassword,
            boolean acceptedTerms
    ) {
        boolean isPhoneValid = checkPhoneFormat(phone);
        boolean isEmailValid = checkEmailFormat(email);

        if (!isPhoneValid || !isEmailValid) {
            return;
        }

        execute(
                registerRepository.register(
                        lastName.trim(),
                        firstName.trim(),
                        phone.trim(),
                        email.trim(),
                        password,
                        confirmPassword,
                        acceptedTerms
                ),
                registerState
        );
    }
}
