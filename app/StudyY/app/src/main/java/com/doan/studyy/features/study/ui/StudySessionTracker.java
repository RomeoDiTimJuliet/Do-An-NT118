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
 * Tính giờ học (flashcard, luyện đề, ...) vào study-session của server theo loại hoạt động.
 *
 * <p>Mở màn học thì {@link #start()}, tạm dừng hoặc xong lượt thì {@link #stop()}:
 * mỗi lần là một phiên, nên thời gian chỉ tính lúc màn hình đang mở. Heartbeat
 * mỗi 45 giây để server không coi là app đã chết. Nếu server đang giữ một phiên
 * loại khác (vd học ngoài app) thì không đụng vào phiên đó.
 *
 * <p>Gọi từ main thread.
 */
public final class StudySessionTracker {

    private static final long HEARTBEAT_MILLIS = 45_000L;

    /** Executor dùng chung để mọi lệnh start/end tới server đi theo đúng thứ tự. */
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
                    // Lần sau thử lại; mất vài nhịp chỉ làm server chốt sớm hơn.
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
                // Server trả lại phiên đang mở của loại khác. Phiên WAITING/PAUSED không tính giờ
                // và server không tự đóng, nên nó chặn flashcard mãi mãi: đóng nó rồi bắt đầu lại.
                if (session != null && GroupStudyGate.mustCloseOther(type,
                        session.getActivityType(), session.isFinished(), session.isCounting())) {
                    repository.end(session.getSessionId()).execute();
                    session = repository.start(type).execute();
                }
                final StudySession started = session;
                main.post(() -> onStarted(started));
            } catch (ApiException | RuntimeException ignored) {
                // Không có mạng vẫn học bình thường; chỉ là không tính vào thống kê.
            }
        });
    }

    private void onStarted(@Nullable StudySession session) {
        if (session == null || session.getActivityType() != type
                || session.isFinished()) {
            return;
        }
        if (!running) {
            // Đã rời màn hình trước khi server trả lời: đóng phiên vừa mở.
            end(session.getSessionId());
            return;
        }
        sessionId = session.getSessionId();
        lastSessionId = sessionId;
        main.removeCallbacks(beat);
        main.postDelayed(beat, HEARTBEAT_MILLIS);
    }

    /** Đang chạy nhưng chưa có phiên trên server (start bị chặn hoặc lỗi mạng). */
    boolean needsRetry() {
        return running && sessionId == null;
    }

    /** Kết thúc phiên đang chạy (nếu có). */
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

    /** Id phiên gần nhất đã bắt đầu, để gắn vào kết quả học; {@code null} nếu chưa có. */
    @Nullable
    public Long lastSessionId() {
        return lastSessionId;
    }

    private void end(long id) {
        EXECUTOR.execute(() -> {
            try {
                repository.end(id).execute();
            } catch (ApiException | RuntimeException ignored) {
                // Server tự đóng phiên khi hết heartbeat.
            }
        });
    }
}
