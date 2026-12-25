package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Màn hình "Tạm dừng / Rời app": người dùng vừa nhấc máy lên.
 *
 * <p>Đồng hồ đứng yên ở số giây server đã chốt; úp lại máy thì tiếp tục.
 */
public final class PauseViewModel extends StudyViewModel {

    public PauseViewModel() {
        super();
    }

    PauseViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }
}
