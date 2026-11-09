package com.doan.studyy.features.auth.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.model.AuthSession;

public class LoginRepository extends BaseRepository {

    public LoginRepository() {
        super();
    }

    /**
     * Gửi thông tin đăng nhập lên server để kiểm tra với DB.
     * Nếu đúng tài khoản & mật khẩu, tự động lưu accessToken/refreshToken vào SessionManager.
     */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull String username, @NonNull String password) {
        return com.doan.studyy.data.repository.AuthRepository.get()
                .login(username.trim(), password);
    }
}
