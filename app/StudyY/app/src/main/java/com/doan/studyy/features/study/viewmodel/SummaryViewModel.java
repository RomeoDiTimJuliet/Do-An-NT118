package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Màn hình tổng kết sau khi kết thúc phiên.
 *
 * <p>Chỉ đọc số giây server đã chốt ({@code totalActiveSeconds}); không tick
 * thêm, vì phiên đã kết thúc.
 */
public final class SummaryViewModel extends StudyViewModel {

    public SummaryViewModel() {
        super();
    }

    SummaryViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }

    /** Dừng đồng hồ/heartbeat khi đã kết thúc. */
    public void settleAfterFinish() {
        stopTimers();
    }
}
