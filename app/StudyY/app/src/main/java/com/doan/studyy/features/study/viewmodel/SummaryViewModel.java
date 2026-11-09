package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Man hinh tong ket sau khi ket thuc phien.
 *
 * <p>Chi doc so giay server da chot ({@code totalActiveSeconds}); khong tick
 * them, vi phien da ket thuc.
 */
public final class SummaryViewModel extends StudyViewModel {

    public SummaryViewModel() {
        super();
    }

    SummaryViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }

    /** Dung dong ho/heartbeat khi da ket thuc. */
    public void settleAfterFinish() {
        stopTimers();
    }
}
