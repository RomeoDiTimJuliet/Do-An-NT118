package com.doan.studyy.features.auth.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.repository.AuthRepository;

public class LoginRepository extends BaseRepository {

    public LoginRepository() {
        super();
    }

    /**
     * Gửi thông tin đăng nhập lên server để kiểm tra với DB.
     * {@code identifier} có thể là số điện thoại hoặc email — backend tự phân
     * giải, nên màn hình đăng nhập chỉ cần một ô nhập.
     *
     * <p>Nếu đúng tài khoản &amp; mật khẩu, {@link AuthRepository} tự lưu
     * accessToken/refreshToken vào SessionManager.
     */
    @NonNull
    public ApiCall<AuthSession> login(@NonNull String identifier, @NonNull String password) {
        return AuthRepository.get().login(identifier.trim(), password);
    }
}
