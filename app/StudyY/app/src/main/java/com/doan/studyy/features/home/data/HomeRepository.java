package com.doan.studyy.features.home.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiService;
import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.data.model.User;

public class HomeRepository extends BaseRepository {
    
    public HomeRepository() {
        super();
    }

    @NonNull
    public ApiCall<User> getMe() {
        return ApiService.get().me();
    }
}
