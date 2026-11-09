package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Man hinh "Chuan bi hoc ngoai app" — cho nguoi dung up dien thoai xuong.
 *
 * <p>Khong tao phien o day neu {@link TimingViewModel} vua tao: chi tao khi
 * vao thang man hinh nay (back, hoac mo lai app sau khi bi kill).
 */
public final class WaitViewModel extends StudyViewModel {

    public WaitViewModel() {
        super();
    }

    WaitViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }

    /**
     * Dam bao co phien {@code OUTSIDE_STUDY} de goi {@code face-down}.
     *
     * <p>Ba truong hop:
     * <ul>
     *   <li>Timing vua goi {@code start} — dang chay, khong gui lap.</li>
     *   <li>Con phien dang mo (back ve, hoac app bi kill roi mo lai) — dung lai.</li>
     *   <li>Khong co gi — tao phien moi.</li>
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
