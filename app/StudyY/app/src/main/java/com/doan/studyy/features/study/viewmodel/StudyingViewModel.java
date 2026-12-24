package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Màn hình "Đang học ngoài app": đồng hồ đang chạy, cảm biến báo nhấc máy lên.
 *
 * <p>Heartbeat nằm trong {@link StudySessionController} chứ không ở đây, nên
 * xoay màn hình hay chuyển fragment không làm đứt heartbeat.
 */
public final class StudyingViewModel extends StudyViewModel {

    public StudyingViewModel() {
        super();
    }

    StudyingViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }
}
