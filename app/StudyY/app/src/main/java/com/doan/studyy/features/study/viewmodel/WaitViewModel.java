package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Màn hình "Chuẩn bị học ngoài app" — cho người dùng úp điện thoại xuống.
 *
 * <p>Không tạo phiên ở đây nếu {@link TimingViewModel} vừa tạo: chỉ tạo khi
 * vào thẳng màn hình này (back, hoặc mở lại app sau khi bị kill).
 */
public final class WaitViewModel extends StudyViewModel {

    public WaitViewModel() {
        super();
    }

    WaitViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }

    /**
     * Đảm bảo có phiên {@code OUTSIDE_STUDY} để gọi {@code face-down}.
     *
     * <p>Ba trường hợp:
     * <ul>
     *   <li>Timing vừa gọi {@code start} — đang chạy, không gửi lặp.</li>
     *   <li>Còn phiên đang mở (back về, hoặc app bị kill rồi mở lại) — dùng lại.</li>
     *   <li>Không có gì — tạo phiên mới.</li>
     * </ul>
     */
    public void prepare() {
        if (controller.isStarting()) {
            return;
        }
        StudySession current = currentSession();
        if (current != null && !current.isFinished()) {
            return;
        }
        controller.startOutsideStudy();
    }
}
