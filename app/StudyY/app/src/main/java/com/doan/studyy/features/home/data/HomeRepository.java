package com.doan.studyy.features.home.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.model.User;
import com.doan.studyy.data.repository.AuthRepository;

public class HomeRepository extends BaseRepository {

    public HomeRepository() {
        super();
    }

    /** {@code GET /auth/me} — hồ sơ người đang đăng nhập. */
    @NonNull
    public ApiCall<User> getMe() {
        return AuthRepository.get().me();
    }
}
