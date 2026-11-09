package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;

import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Man hinh dau tien cua luong: tao phien {@code OUTSIDE_STUDY}.
 *
 * <p>{@code /study-sessions/start} idempotent o server, nen bam hai lan lien
 * tiep (double-tap, hoac back ve roi bam lai) khong tao hai phien.
 */
public final class TimingViewModel extends StudyViewModel {

    public TimingViewModel() {
        super();
    }

    TimingViewModel(@NonNull StudySessionController controller) {
        super(controller);
    }

    /**
     * Tao phien hoc ngoai app.
     *
     * <p>Khong can kiem tra "da co phien chua": server tra lai phien dang hoat
     * dong neu co, va dong phien treo truoc khi tao phien moi.
     */
    public void startOutsideStudy() {
        StudySession current = currentSession();
        if (current != null && !current.isFinished()
                && current.getActivityType() == com.doan.studyy.data.model.StudyActivityType.OUTSIDE_STUDY) {
            // Dang co phien ngoai app (vi du back ve tu man hinh cho): dung lai.
            return;
        }
        controller.startOutsideStudy();
    }
}
