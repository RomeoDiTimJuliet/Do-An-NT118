package com.doan.studyy.features.study.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiService;
import com.doan.studyy.data.model.User;

public abstract class StudyRepository extends BaseRepository {
    public StudyRepository() {
        super();
    }

    /** Lấy thông tin người dùng */
    @NonNull
    public ApiCall<User> getMe() {
        return ApiService.get().me();
    }
}
