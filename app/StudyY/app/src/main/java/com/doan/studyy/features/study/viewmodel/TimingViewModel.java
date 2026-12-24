package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Màn hình đầu tiên của luồng: tạo phiên {@code OUTSIDE_STUDY}.
 *
 * <p>{@code /study-sessions/start} idempotent ở server, nên bấm hai lần liên
 * tiếp (double-tap, hoặc back về rồi bấm lại) không tạo hai phiên.
 */
public final class TimingViewModel extends StudyViewModel {

    public TimingViewModel() {
        super();
    }

    TimingViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }

    /**
     * Tạo phiên học ngoài app.
     *
     * <p>Không cần kiểm tra "đã có phiên chưa": server trả lại phiên đang hoạt
     * động nếu có, và đóng phiên treo trước khi tạo phiên mới.
     */
    public void startOutsideStudy() {
        StudySession current = currentSession();
        if (current != null && !current.isFinished()
                && current.getActivityType() == com.doan.studyy.data.model.StudyActivityType.OUTSIDE_STUDY) {
            // Đang có phiên ngoài app (ví dụ back về từ màn hình chờ): dùng lại.
            return;
        }
        controller.startOutsideStudy();
    }
}
