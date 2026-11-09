package com.doan.studyy.features.auth.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.base.BaseViewModel;
import com.doan.studyy.core.utils.ValidationUtils;

public abstract class AuthViewModel extends BaseViewModel {

    // LiveData dùng chung để báo lỗi định dạng Username (Email hoặc SDT)
    private final MutableLiveData<Boolean> usernameFormatValid = new MutableLiveData<>();

    // Trả về LiveData trạng thái định dạng username hợp lệ hay không
    public LiveData<Boolean> getUsernameFormatValid() {
        return usernameFormatValid;
    }

    // Kiểm tra định dạng username (số điện thoại VN hoặc Gmail) và cập nhật LiveData
    // Dùng chung cho Login, Register, Forgot Password...
    public boolean validateUsername(String username) {
        boolean isValid = ValidationUtils.isValidUsernameOrContact(username);
        usernameFormatValid.setValue(isValid);
        return isValid;
    }
}
