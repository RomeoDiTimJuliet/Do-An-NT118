package com.doan.studyy.features.study.ui;

import android.os.Handler;
import android.os.Looper;

import com.doan.studyy.data.model.StudyActivityType;

/**
 * Tính giờ học nhóm vào thống kê (activityType GROUP_STUDY) trong lúc đang ở phòng họp.
 *
 * <p>Do {@link com.doan.studyy.features.room.data.MeetingClient} điều khiển: kết nối xong thì
 * {@link #setInCall(boolean) setInCall(true)}, rời phòng thì {@code false}. Cuộc gọi sống ngoài
 * vòng đời Fragment nên màn hình đóng hay vào PiP vẫn được tính. Khi Flashcard / Luyện đề mở,
 * {@link StudySessionTracker} gọi {@link #hold()} để nhường (xem {@link GroupStudyGate}).
 */
public final class GroupStudyTracker {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final GroupStudyGate GATE = new GroupStudyGate();
    private static final StudySessionTracker TRACKER =
            new StudySessionTracker(StudyActivityType.GROUP_STUDY);

    private static final long RETRY_MILLIS = 20_000L;

    /** Phien nhom co the bi chan (phien khac dang mo) hoac start loi mang: thu lai den khi co. */
    private static final Runnable RETRY = new Runnable() {
        @Override
        public void run() {
            if (!GATE.shouldRun()) {
                return;
            }
            if (TRACKER.needsRetry()) {
                TRACKER.stop();
                TRACKER.start();
            }
            MAIN.postDelayed(this, RETRY_MILLIS);
        }
    };

    private GroupStudyTracker() {
    }

    /** Gọi từ luồng bất kỳ. */
    public static void setInCall(boolean value) {
        onMain(() -> {
            GATE.setInCall(value);
            apply();
        });
    }

    /** Gọi từ main, ngay trước khi tracker Flashcard / Luyện đề gửi yêu cầu bắt đầu. */
    public static void hold() {
        onMain(() -> {
            GATE.hold();
            apply();
        });
    }

    public static void release() {
        onMain(() -> {
            GATE.release();
            apply();
        });
    }

    private static void apply() {
        MAIN.removeCallbacks(RETRY);
        if (GATE.shouldRun()) {
            TRACKER.start();
            MAIN.postDelayed(RETRY, RETRY_MILLIS);
        } else {
            TRACKER.stop();
        }
    }

    /** Chạy ngay nếu đã ở main để phiên nhóm được đóng trước khi phiên Flashcard / Luyện đề mở. */
    private static void onMain(Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            r.run();
        } else {
            MAIN.post(r);
        }
    }
}
