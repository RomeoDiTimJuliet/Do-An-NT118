package com.doan.studyy.features.study.ui;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.data.StudyRepository;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tinh gio hoc (flashcard, luyen de, ...) vao study-session cua server theo loai hoat dong.
 *
 * <p>Mo man hoc thi {@link #start()}, tam dung hoac xong luot thi {@link #stop()}:
 * moi lan la mot phien, nen thoi gian chi tinh luc man hinh dang mo. Heartbeat
 * moi 45 giay de server khong coi la app da chet. Neu server dang giu mot phien
 * loai khac (vd hoc ngoai app) thi khong dung vao phien do.
 *
 * <p>Goi tu main thread.
 */
public final class StudySessionTracker {

    private static final long HEARTBEAT_MILLIS = 45_000L;

    /** Executor dung chung de moi lenh start/end toi server di theo dung thu tu. */
    public static ExecutorService sharedExecutor() {
        return EXECUTOR;
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "studyy-study-session");
        thread.setDaemon(true);
        return thread;
    });

    private final StudyRepository repository = new StudyRepository();
    private final StudyActivityType type;
    private final Handler main = new Handler(Looper.getMainLooper());

    public StudySessionTracker(@androidx.annotation.NonNull StudyActivityType type) {
        this.type = type;
    }

    private boolean running;
    /** Đang giữ chỗ so với phiên học nhóm (xem {@link GroupStudyTracker}). */
    private boolean holdingGroup;
    @Nullable
    private Long sessionId;
    @Nullable
    private Long lastSessionId;

    private final Runnable beat = new Runnable() {
        @Override
        public void run() {
            Long id = sessionId;
            if (!running || id == null) {
                return;
            }
            EXECUTOR.execute(() -> {
                try {
                    repository.heartbeat(id).execute();
                } catch (ApiException | RuntimeException ignored) {
                    // Lan sau thu lai; mat vai nhip chi lam server chot som hon.
                }
            });
            main.postDelayed(this, HEARTBEAT_MILLIS);
        }
    };

    public void start() {
        if (running) {
            return;
        }
        running = true;
        // Học nhóm nhường chỗ: đóng phiên nhóm trước khi phiên này gửi yêu cầu bắt đầu,
        // để cùng lúc chỉ có một phiên tính giờ (không cộng đôi).
        if (type != StudyActivityType.GROUP_STUDY && !holdingGroup) {
            holdingGroup = true;
            GroupStudyTracker.hold();
        }
        EXECUTOR.execute(() -> {
            try {
                StudySession session = repository.start(type).execute();
                // Server tra lai phien dang mo cua loai khac. Phien WAITING/PAUSED khong tinh gio
                // va server khong tu dong, nen no chan flashcard mai mai: dong no roi bat dau lai.
                if (session != null && GroupStudyGate.mustCloseOther(type,
                        session.getActivityType(), session.isFinished(), session.isCounting())) {
                    repository.end(session.getSessionId()).execute();
                    session = repository.start(type).execute();
                }
                final StudySession started = session;
                main.post(() -> onStarted(started));
            } catch (ApiException | RuntimeException ignored) {
                // Khong co mang van hoc binh thuong; chi la khong tinh vao thong ke.
            }
        });
    }

    private void onStarted(@Nullable StudySession session) {
        if (session == null || session.getActivityType() != type
                || session.isFinished()) {
            return;
        }
        if (!running) {
            // Da roi man hinh truoc khi server tra loi: dong phien vua mo.
            end(session.getSessionId());
            return;
        }
        sessionId = session.getSessionId();
        lastSessionId = sessionId;
        main.removeCallbacks(beat);
        main.postDelayed(beat, HEARTBEAT_MILLIS);
    }

    /** Dang chay nhung chua co phien tren server (start bi chan hoac loi mang). */
    boolean needsRetry() {
        return running && sessionId == null;
    }

    /** Ket thuc phien dang chay (neu co). */
    public void stop() {
        running = false;
        main.removeCallbacks(beat);
        Long id = sessionId;
        sessionId = null;
        if (id != null) {
            end(id);
        }
        // Sau khi yêu cầu kết thúc đã vào hàng đợi: phiên nhóm (nếu còn trong cuộc gọi) mở lại sau.
        if (holdingGroup) {
            holdingGroup = false;
            GroupStudyTracker.release();
        }
    }

    /** Id phien gan nhat da bat dau, de gan vao ket qua hoc; {@code null} neu chua co. */
    @Nullable
    public Long lastSessionId() {
        return lastSessionId;
    }

    private void end(long id) {
        EXECUTOR.execute(() -> {
            try {
                repository.end(id).execute();
            } catch (ApiException | RuntimeException ignored) {
                // Server tu dong phien khi het heartbeat.
            }
        });
    }
}
