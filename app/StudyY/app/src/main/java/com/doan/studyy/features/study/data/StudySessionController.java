package com.doan.studyy.features.study.data;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.ui.GroupStudyTracker;
import com.doan.studyy.features.study.ui.StudySessionTracker;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Giữ trạng thái phiên học ngoài app trong suốt cả luồng màn hình
 * (chọn cách ghi nhận -> chờ úp máy -> đang học -> tạm dừng -> tổng kết).
 *
 * <h3>Vì sao là singleton chứ không phải ViewModel</h3>
 * <p>Bốn màn hình của luồng này là bốn destination khác nhau. Nếu mỗi màn hình
 * tự tạo {@code ViewModel} riêng thì id phiên, đồng hồ đếm và heartbeat sẽ mất
 * mỗi lần chuyển màn hình — đúng thứ mà người dùng để ý nhất.
 *
 * <h3>Server là nguồn sự thật về thời gian</h3>
 * <p>{@code totalActiveSeconds} do server tính. Đồng hồ trên màn hình chỉ tick
 * thêm phần trôi qua kể từ {@code serverTime} của lần response gần nhất, và chỉ
 * khi đang {@link com.doan.studyy.data.model.StudySessionStatus#STUDYING}.
 * Mỗi lần {@link #refreshActive()} hoặc heartbeat, mốc {@code serverTime} được
 * đặt lại.
 *
 * <h3>Heartbeat</h3>
 * <p>Gửi mỗi {@link #HEARTBEAT_INTERVAL_MILLIS} khi phiên đang STUDYING. Không
 * có heartbeat thì job quét của server sẽ đóng phiên sau ~2 phút (coi app đã
 * chết) và cắt thời gian ở mốc heartbeat cuối.
 */
public final class StudySessionController {

    /** Chu kỳ heartbeat. Backend cho phép trễ 120s, nên 45s là an toàn. */
    public static final long HEARTBEAT_INTERVAL_MILLIS = 45_000L;

    /** Chu kỳ cập nhật đồng hồ trên UI. */
    private static final long TICK_INTERVAL_MILLIS = 1_000L;

    /**
     * Số lần gửi {@code face-down}/{@code pick-up} (kể cả lần đầu).
     *
     * <p>3 lần cách nhau {@link #SENSOR_RETRY_DELAY_MILLIS} đủ để vượt một
     * khoảng mất sóng ngắn khi điện thoại đang đặt trên bàn.
     */
    private static final int SENSOR_RETRY_ATTEMPTS = 3;

    private static final long SENSOR_RETRY_DELAY_MILLIS = 1_500L;

    private static volatile StudySessionController instance;

    private final StudyRepository repository;
    /** Chung hàng đợi với tracker Flashcard / Luyện đề / Học nhóm để lệnh tới server đúng thứ tự. */
    private final ExecutorService executor = StudySessionTracker.sharedExecutor();

    /** Đang giữ chỗ so với phiên học nhóm (server chỉ cho một phiên đang mở). */
    private boolean holdingGroup;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Phiên hiện tại; null nghĩa là không có phiên nào. */
    private final MutableLiveData<StudySession> session = new MutableLiveData<>(null);

    /** Số giây học để hiển thị, cập nhật mỗi giây trong lúc STUDYING. */
    private final MutableLiveData<Long> displaySeconds = new MutableLiveData<>(0L);

    /** Lỗi gần nhất (hiện Snackbar/Toast ở Fragment). */
    private final MutableLiveData<ApiException> error = new MutableLiveData<>();

    private boolean ticking;
    private boolean heartbeatScheduled;

    /** Request {@code start} đang chạy. */
    private boolean starting;

    /**
     * Người dùng đã úp máy trước khi phiên về. Gửi {@code face-down} ngay khi
     * có phiên, nếu không đồng hồ sẽ không chạy dù máy đang úp.
     */
    private boolean pendingFaceDown;

    /**
     * Người dùng bấm kết thúc trước khi request {@code start} xong.
     * Gửi {@code end} ngay khi phiên về, nếu không phiên WAITING sẽ nằm lại
     * trên server đến khi job quét dọn.
     */
    private boolean pendingFinish;

    /**
     * Thế hệ của luồng học. Tăng mỗi khi bắt đầu luồng mới.
     *
     * <p>Chặn kết quả cũ ghi đè lên trạng thái mới: vd người dùng kết thúc
     * phiên, thoát ra, rồi bắt đầu phiên mới rất nhanh — response {@code end}
     * của phiên cũ về muộn sẽ đẩy màn hình về trang tổng kết sai.
     */
    private int generation;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!ticking) {
                return;
            }
            StudySession current = session.getValue();
            if (current != null) {
                displaySeconds.setValue(current.projectSecondsAt(System.currentTimeMillis()));
            }
            mainHandler.postDelayed(this, TICK_INTERVAL_MILLIS);
        }
    };

    private final Runnable heartbeatTask = new Runnable() {
        @Override
        public void run() {
            if (!heartbeatScheduled) {
                return;
            }
            StudySession current = session.getValue();
            if (current != null && current.isCounting()) {
                sendHeartbeat(current.getSessionId());
            }
            mainHandler.postDelayed(this, HEARTBEAT_INTERVAL_MILLIS);
        }
    };

    private StudySessionController(@NonNull StudyRepository repository) {
        this.repository = repository;
    }

    /** Controller dùng chung; cần {@code ApiClient} đã được cài đặt. */
    @NonNull
    public static StudySessionController get() {
        StudySessionController current = instance;
        if (current == null) {
            synchronized (StudySessionController.class) {
                current = instance;
                if (current == null) {
                    current = new StudySessionController(new StudyRepository());
                    instance = current;
                }
            }
        }
        return current;
    }

    /** Dùng cho test. */
    public static void setInstanceForTest(@Nullable StudySessionController controller) {
        instance = controller;
    }

    // ------------------------------------------------------------------ state

    @NonNull
    public LiveData<StudySession> getSession() {
        return session;
    }

    @NonNull
    public LiveData<Long> getDisplaySeconds() {
        return displaySeconds;
    }

    @NonNull
    public LiveData<ApiException> getError() {
        return error;
    }

    @Nullable
    public StudySession currentSession() {
        return session.getValue();
    }

    public void clearError() {
        error.setValue(null);
    }

    // ------------------------------------------------------------------ actions

    /**
     * Bắt đầu phiên {@code OUTSIDE_STUDY} (WAITING, chưa tính giờ).
     *
     * <p>Idempotent: bấm liên tiếp hay vào lại màn hình không tạo hai phiên
     * (server cũng chặn bằng unique index).
     *
     * <p>Xóa phiên cũ trước khi gửi request: phiên cũ đã {@code COMPLETED}
     * nhưng vẫn nằm trong LiveData, và màn hình "chuẩn bị" sẽ nhìn thấy nó rồi
     * nhảy sang trang tổng kết của phiên trước.
     */
    public void startOutsideStudy() {
        if (!holdingGroup) {
            holdingGroup = true;
            GroupStudyTracker.hold();
        }
        generation++;
        pendingFinish = false;
        session.setValue(null);
        displaySeconds.setValue(0L);
        starting = true;
        run(repository.start(StudyActivityType.OUTSIDE_STUDY));
    }

    /** True khi request {@code start} đang chạy (chưa có phiên để thao tác). */
    public boolean isStarting() {
        return starting;
    }

    /**
     * Lấy lại phiên đang hoạt động từ server.
     *
     * <p>Dùng khi mở lại app sau khi bị kill: nếu vẫn còn phiên thì vào thẳng
     * màn hình đang học, không tạo phiên mới (server chặn 1 phiên/user).
     */
    public void refreshActive() {
        run(repository.activeOutsideStudy());
    }

    /**
     * Lấy lại phiên chỉ khi cần.
     *
     * <p>Màn hình đang học gọi hàm này trong {@code onResume}: nếu phiên đang
     * chạy thì không cần hỏi server (heartbeat đã làm việc đó), tránh một vòng
     * mạng mỗi lần xoay màn hình.
     */
    public void refreshActiveIfIdle() {
        StudySession current = session.getValue();
        if (starting || (current != null && current.isCounting())) {
            return;
        }
        run(repository.activeOutsideStudy());
    }

    /**
     * Báo server "úp máy xuống": bắt đầu/tiếp tục tính giờ.
     *
     * <p>Nếu request {@code start} chưa xong (người dùng úp máy rất nhanh),
     * ghi nhớ ý định và gửi ngay khi phiên về — nếu không, cảm biến báo úp
     * máy nhưng server không hề biết và đồng hồ không chạy.
     *
     * <p>Phiên đã kết thúc thì bỏ qua: service có thể còn nhận sự kiện cảm biến
     * trong khoảng vài trăm mili giây trước khi {@code stopService} có hiệu lực,
     * và gửi lệnh cho phiên đã đóng chỉ tạo lỗi 4xx vô nghĩa.
     */
    public void faceDown() {
        StudySession current = session.getValue();
        if (current == null) {
            pendingFaceDown = true;
            return;
        }
        if (current.isFinished()) {
            return;
        }
        sendSensorCommand(current.getSessionId(), true, SENSOR_RETRY_ATTEMPTS);
    }

    /** Báo server "nhấc máy lên": tạm dừng, cộng dồn thời gian. */
    public void pickUp() {
        StudySession current = session.getValue();
        if (current == null || current.isFinished()) {
            return;
        }
        sendSensorCommand(current.getSessionId(), false, SENSOR_RETRY_ATTEMPTS);
    }

    /** Kết thúc phiên và chốt số giây. */
    public void finish() {
        StudySession current = session.getValue();
        if (current == null) {
            // Request start chưa về: nhớ lại để đóng phiên ngay khi có id.
            pendingFinish = true;
            return;
        }
        if (current.isFinished()) {
            return;
        }
        run(repository.end(current.getSessionId()));
    }

    /** Dừng đồng hồ và heartbeat (khi rời hẳn luồng màn hình). */
    public void stopTimers() {
        ticking = false;
        heartbeatScheduled = false;
        mainHandler.removeCallbacks(ticker);
        mainHandler.removeCallbacks(heartbeatTask);
    }

    /**
     * Quên phiên đã kết thúc khi rời hẳn luồng màn hình.
     *
     * <h3>Vì sao phải xóa</h3>
     * <p>Đây là singleton sống theo tiến trình. Phiên {@code COMPLETED} nằm lại
     * trong {@link #session}, nên lần sau vào luồng học ngoài app (từ Timing,
     * hoặc mở lại app) màn hình sẽ đọc thấy phiên cũ và nhảy thẳng tới trang
     * tổng kết của phiên trước — người dùng tưởng mình vừa học xong dù chưa bắt
     * đầu. Xóa lúc thoát là đường chắc chắn nhất, không phụ thuộc thứ tự
     * navigation.
     *
     * <p>Chỉ xóa khi phiên đã đóng: đang có phiên chạy mà xóa sẽ làm mất đồng
     * hồ và heartbeat của phiên thật.
     */
    public void clearIfFinished() {
        StudySession current = session.getValue();
        if (current == null || !current.isFinished()) {
            return;
        }
        stopTimers();
        session.setValue(null);
        displaySeconds.setValue(0L);
        pendingFaceDown = false;
        pendingFinish = false;
        releaseGroup();
    }

    // ------------------------------------------------------------------ internals

    private void run(@NonNull ApiCall<StudySession> call) {
        int expected = generation;
        executor.execute(() -> {
            try {
                StudySession result = call.execute();
                mainHandler.post(() -> {
                    if (expected == generation) {
                        applySession(result);
                    }
                });
            } catch (ApiException e) {
                starting = false;
                mainHandler.post(() -> {
                    if (expected == generation) {
                        error.setValue(e);
                    }
                });
            } catch (RuntimeException e) {
                starting = false;
                mainHandler.post(() -> {
                    if (expected == generation) {
                        error.setValue(new ApiException(
                                ApiException.Kind.UNKNOWN,
                                0,
                                "Đã xảy ra lỗi không mong đợi. Vui lòng thử lại.",
                                e
                        ));
                    }
                });
            }
        });
    }

    /**
     * Gửi {@code face-down}/{@code pick-up} có thử lại.
     *
     * <h3>Vì sao phải thử lại</h3>
     * <p>Hai lệnh này **đi theo cặp**: mỗi {@code face-down} phải có đúng một
     * {@code pick-up}. Mất một lệnh là hỏng số liệu, không phải chỉ hiện lỗi:
     * <ul>
     *   <li>{@code pick-up} thất bại -> server vẫn {@code STUDYING}, đồng hồ
     *       chạy mãi dù người dùng đã nhấc máy lên.</li>
     *   <li>{@code face-down} thất bại -> cảm biến tiệm cận là cảm biến
     *       on-change, nó không báo lại giá trị cũ, nên người dùng phải nhấc
     *       lên rồi che lại mới có tác dụng — họ sẽ tưởng tính năng hỏng.</li>
     * </ul>
     * <p>Lỗi mạng tạm thời là chuyện thường (điện thoại đang úp xuống bàn, sóng
     * yếu). Vì vậy thử lại vài lần trước khi báo lỗi.
     */
    private void sendSensorCommand(long sessionId, boolean faceDown, int attemptsLeft) {
        int expected = generation;
        executor.execute(() -> {
            try {
                ApiCall<StudySession> call = faceDown
                        ? repository.faceDown(sessionId)
                        : repository.pickUp(sessionId);
                StudySession result = call.execute();
                mainHandler.post(() -> {
                    if (expected == generation) {
                        applySession(result);
                    }
                });
            } catch (ApiException e) {
                if (attemptsLeft > 1 && isRetryable(e)) {
                    mainHandler.postDelayed(
                            () -> sendSensorCommand(sessionId, faceDown, attemptsLeft - 1),
                            SENSOR_RETRY_DELAY_MILLIS);
                } else if (expected == generation) {
                    mainHandler.post(() -> error.setValue(e));
                }
            } catch (RuntimeException e) {
                if (expected == generation) {
                    mainHandler.post(() -> error.setValue(new ApiException(
                            ApiException.Kind.UNKNOWN,
                            0,
                            "Đã xảy ra lỗi không mong đợi. Vui lòng thử lại.",
                            e
                    )));
                }
            }
        });
    }

    /**
     * Lỗi tạm thời có thể thử lại.
     *
     * <p>Mạng/timeout thì thử lại có ý nghĩa; 401/404/409 thì không — phiên đã
     * không còn hoặc token sai, gửi lại bao nhiêu lần cũng vậy.
     */
    private static boolean isRetryable(@NonNull ApiException e) {
        switch (e.getKind()) {
            case NETWORK:
            case TIMEOUT:
            case SERVER:
            case UNKNOWN:
                return true;
            default:
                return false;
        }
    }

    private void sendHeartbeat(long sessionId) {
        int expected = generation;
        executor.execute(() -> {
            try {
                StudySession result = repository.heartbeat(sessionId).execute();
                mainHandler.post(() -> {
                    if (expected == generation) {
                        applySession(result);
                    }
                });
            } catch (ApiException e) {
                // Heartbeat lỗi mạng thì bỏ qua: lần sau thử lại. Chỉ báo lỗi
                // khi phiên đã bị server đóng (401/404) để UI biết mà thoát.
                if (e.getKind() == ApiException.Kind.NOT_FOUND
                        || e.getKind() == ApiException.Kind.UNAUTHORIZED) {
                    mainHandler.post(() -> {
                        if (expected == generation) {
                            error.setValue(e);
                        }
                    });
                }
            }
        });
    }

    private void releaseGroup() {
        if (holdingGroup) {
            holdingGroup = false;
            GroupStudyTracker.release();
        }
    }

    private void applySession(@Nullable StudySession result) {
        starting = false;
        session.setValue(result);
        if (result == null || result.isFinished()) {
            releaseGroup();
        }

        if (result == null) {
            stopTimers();
            displaySeconds.setValue(0L);
            pendingFaceDown = false;
            pendingFinish = false;
            return;
        }

        displaySeconds.setValue(result.projectSecondsAt(System.currentTimeMillis()));

        if (result.isCounting()) {
            startTimers();
        } else {
            stopTimers();
        }

        // Người dùng đã úp máy trong lúc chờ {@code start}: gửi ngay, nếu
        // không đồng hồ sẽ đứng ở 0 dù máy đang úp.
        if (pendingFaceDown) {
            pendingFaceDown = false;
            if (result.getStatus() == com.doan.studyy.data.model.StudySessionStatus.WAITING
                    || result.getStatus() == com.doan.studyy.data.model.StudySessionStatus.PAUSED) {
                faceDown();
            }
        }

        // Người dùng đã bấm kết thúc trong lúc chờ {@code start}: đóng phiên
        // ngay, nếu không phiên WAITING nằm lại trên server.
        if (pendingFinish) {
            pendingFinish = false;
            if (!result.isFinished()) {
                finish();
            }
        }
    }

    private void startTimers() {
        if (!ticking) {
            ticking = true;
            mainHandler.post(ticker);
        }
        if (!heartbeatScheduled) {
            heartbeatScheduled = true;
            mainHandler.postDelayed(heartbeatTask, HEARTBEAT_INTERVAL_MILLIS);
        }
    }
}
