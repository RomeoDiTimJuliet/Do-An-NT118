package com.doan.studyy.features.auth.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.features.auth.data.LoginRepository;

public class LoginViewModel extends AuthViewModel {
    //create a new instance of LoginRepository
    private final LoginRepository loginRepository = new LoginRepository();

    private final MutableLiveData<Resource<AuthSession>> loginState = new MutableLiveData<>();
    private final MutableLiveData<Boolean> passwordEmptyError = new MutableLiveData<>();

    public LiveData<Resource<AuthSession>> getLoginState() {
        return loginState;
    }

    public LiveData<Boolean> getPasswordEmptyError() {
        return passwordEmptyError;
    }

    // Nhận username/password từ UI, kiểm tra định dạng và gửi request đăng nhập
    public void login(String username, String password) {
        // Kiểm tra định dạng username (SĐT hoặc Gmail)
        if (!validateUsername(username)) {
            return;
        }

        // Kiểm tra mật khẩu không được để trống
        if (password == null || password.isEmpty()) {
            passwordEmptyError.setValue(true);
            return;
        }
        passwordEmptyError.setValue(false);

        // Gọi xuống Repository để xử lý đăng nhập trên luồng nền
        execute(loginRepository.login(username, password), loginState);
    }
}
