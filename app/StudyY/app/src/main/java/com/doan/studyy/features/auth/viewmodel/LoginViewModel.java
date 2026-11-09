package com.doan.studyy.features.auth.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.repository.AuthRepository;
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

    // ------------------------------------------------------------------ google

    /** Trang thai dung chung cho ca dang nhap thuong va dang nhap Google. */
    private final MutableLiveData<Resource<GoogleLoginResult>> googleState =
            new MutableLiveData<>();

    @NonNull
    public LiveData<Resource<GoogleLoginResult>> getGoogleState() {
        return googleState;
    }

    /**
     * Doi Google ID token thanh phien StudyY.
     *
     * <p>Ket qua co the la: co phien (vao thang trang chu), hoac linkToken +
     * nextStep (phai qua man hinh hoan tat).
     */
    public void loginWithGoogle(@NonNull String idToken) {
        execute(AuthRepository.get().loginWithGoogle(idToken), googleState);
    }
}
