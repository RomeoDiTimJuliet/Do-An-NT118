package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Man hinh "Dang hoc ngoai app": dong ho dang chay, cam bien bao nhac may len.
 *
 * <p>Heartbeat nam trong {@link StudySessionController} chu khong o day, nen
 * xoay man hinh hay chuyen fragment khong lam dut heartbeat.
 */
public final class StudyingViewModel extends StudyViewModel {

    public StudyingViewModel() {
        super();
    }

    StudyingViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }
}
