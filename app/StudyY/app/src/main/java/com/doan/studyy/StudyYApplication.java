package com.doan.studyy;

import android.app.Application;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.pref.SessionManager;

/**
 * Giữ hai dependency toàn cục cần {@code Context}:
 * {@link SessionManager} và {@link ApiClient}.
 *
 * <p>Khởi tạo ở đây thay vì trong {@code MainActivity} để mọi entry point
 * (Activity, BroadcastReceiver, WorkManager...) đều có client dùng được,
 * và để không khởi tạo lại khi Activity bị tạo lại.
 */
public final class StudyYApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        initialize(this);
    }

    /**
     * Tách khỏi {@link #onCreate()} để test gọi được mà không cần
     * Application thật.
     */
    static void initialize(@NonNull Application application) {
        SessionManager sessionManager = SessionManager.install(application);
        ApiClient.install(sessionManager);
    }
}
