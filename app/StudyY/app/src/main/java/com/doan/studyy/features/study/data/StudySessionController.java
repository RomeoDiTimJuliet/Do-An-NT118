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

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Giu trang thai phien hoc ngoai app trong suot ca luong man hinh
 * (chon cach ghi nhan -> cho up may -> dang hoc -> tam dung -> tong ket).
 *
 * <h3>Vi sao la singleton chu khong phai ViewModel</h3>
 * <p>Bon man hinh cua luong nay la bon destination khac nhau. Neu moi man hinh
 * tu tao {@code ViewModel} rieng thi id phien, dong ho dem va heartbeat se mat
 * moi lan chuyen man hinh — dung thu ma nguoi dung de y nhat.
 *
 * <h3>Server la nguon su that ve thoi gian</h3>
 * <p>{@code totalActiveSeconds} do server tinh. Dong ho tren man hinh chi tick
 * them phan troi qua ke tu {@code serverTime} cua lan response gan nhat, va chi
 * khi dang {@link com.doan.studyy.data.model.StudySessionStatus#STUDYING}.
 * Moi lan {@link #refreshActive()} hoac heartbeat, moc {@code serverTime} duoc
 * dat lai.
 *
 * <h3>Heartbeat</h3>
 * <p>Gui moi {@link #HEARTBEAT_INTERVAL_MILLIS} khi phien dang STUDYING. Khong
 * co heartbeat thi job quet cua server se dong phien sau ~2 phut (coi app da
 * chet) va cat thoi gian o moc heartbeat cuoi.
 */
public final class StudySessionController {

    /** Chu ky heartbeat. Backend cho phep tre 120s, nen 45s la an toan. */
    public static final long HEARTBEAT_INTERVAL_MILLIS = 45_000L;

    /** Chu ky cap nhat dong ho tren UI. */
    private static final long TICK_INTERVAL_MILLIS = 1_000L;

    private static volatile StudySessionController instance;

    private final StudyRepository repository;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "studyy-study-session");
        thread.setDaemon(true);
        return thread;
    });

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Phien hien tai; null nghia la khong co phien nao. */
    private final MutableLiveData<StudySession> session = new MutableLiveData<>(null);

    /** So giay hoc de hien thi, cap nhat moi giay trong luc STUDYING. */
    private final MutableLiveData<Long> displaySeconds = new MutableLiveData<>(0L);

    /** Loi gan nhat (hien Snackbar/Toast o Fragment). */
    private final MutableLiveData<ApiException> error = new MutableLiveData<>();

    private boolean ticking;
    private boolean heartbeatScheduled;

    /** Request {@code start} dang chay. */
    private boolean starting;

    /**
     * Nguoi dung da up may truoc khi phien ve. Gui {@code face-down} ngay khi
     * co phien, neu khong dong ho se khong chay du may dang up.
     */
    private boolean pendingFaceDown;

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

    /** Controller dung chung; can {@code ApiClient} da duoc cai dat. */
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

    /** Dung cho test. */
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
     * Bat dau phien {@code OUTSIDE_STUDY} (WAITING, chua tinh gio).
     *
     * <p>Idempotent: bam lien tiep hay vao lai man hinh khong tao hai phien
     * (server cung chan bang unique index).
     */
    public void startOutsideStudy() {
        starting = true;
        run(repository.start(StudyActivityType.OUTSIDE_STUDY));
    }

    /** True khi request {@code start} dang chay (chua co phien de thao tac). */
    public boolean isStarting() {
        return starting;
    }

    /**
     * Lay lai phien dang hoat dong tu server.
     *
     * <p>Dung khi mo lai app sau khi bi kill: neu van con phien thi vao thang
     * man hinh dang hoc, khong tao phien moi (server chan 1 phien/user).
     */
    public void refreshActive() {
        run(repository.activeOutsideStudy());
    }

    /**
     * Lay lai phien chi khi can.
     *
     * <p>Man hinh dang hoc goi ham nay trong {@code onResume}: neu phien dang
     * chay thi khong can hoi server (heartbeat da lam viec do), tranh mot vong
     * mang moi lan xoay man hinh.
     */
    public void refreshActiveIfIdle() {
        StudySession current = session.getValue();
        if (starting || (current != null && current.isCounting())) {
            return;
        }
        run(repository.activeOutsideStudy());
    }

    /**
     * Bao server "up may xuong": bat dau/tiep tuc tinh gio.
     *
     * <p>Neu request {@code start} chua xong (nguoi dung up may rat nhanh),
     * ghi nho y dinh va gui ngay khi phien ve — neu khong, cam bien bao up
     * may nhung server khong he biet va dong ho khong chay.
     */
    public void faceDown() {
        StudySession current = session.getValue();
        if (current == null) {
            pendingFaceDown = true;
            return;
        }
        run(repository.faceDown(current.getSessionId()));
    }

    /** Bao server "nhac may len": tam dung, cong don thoi gian. */
    public void pickUp() {
        StudySession current = session.getValue();
        if (current == null) {
            return;
        }
        run(repository.pickUp(current.getSessionId()));
    }

    /** Ket thuc phien va chot so giay. */
    public void finish() {
        StudySession current = session.getValue();
        if (current == null) {
            return;
        }
        run(repository.end(current.getSessionId()));
    }

    /** Dung dong ho va heartbeat (khi roi han luong man hinh). */
    public void stopTimers() {
        ticking = false;
        heartbeatScheduled = false;
        mainHandler.removeCallbacks(ticker);
        mainHandler.removeCallbacks(heartbeatTask);
    }

    // ------------------------------------------------------------------ internals

    private void run(@NonNull ApiCall<StudySession> call) {
        executor.execute(() -> {
            try {
                StudySession result = call.execute();
                mainHandler.post(() -> applySession(result));
            } catch (ApiException e) {
                starting = false;
                mainHandler.post(() -> error.setValue(e));
            } catch (RuntimeException e) {
                starting = false;
                mainHandler.post(() -> error.setValue(new ApiException(
                        ApiException.Kind.UNKNOWN,
                        0,
                        "Đã xảy ra lỗi không mong đợi. Vui lòng thử lại.",
                        e
                )));
            }
        });
    }

    private void sendHeartbeat(long sessionId) {
        executor.execute(() -> {
            try {
                StudySession result = repository.heartbeat(sessionId).execute();
                mainHandler.post(() -> applySession(result));
            } catch (ApiException e) {
                // Heartbeat loi mang thi bo qua: lan sau thu lai. Chi bao loi
                // khi phien da bi server dong (401/404) de UI biet ma thoat.
                if (e.getKind() == ApiException.Kind.NOT_FOUND
                        || e.getKind() == ApiException.Kind.UNAUTHORIZED) {
                    mainHandler.post(() -> error.setValue(e));
                }
            }
        });
    }

    private void applySession(@Nullable StudySession result) {
        starting = false;
        session.setValue(result);

        if (result == null) {
            stopTimers();
            displaySeconds.setValue(0L);
            pendingFaceDown = false;
            return;
        }

        displaySeconds.setValue(result.projectSecondsAt(System.currentTimeMillis()));

        if (result.isCounting()) {
            startTimers();
        } else {
            stopTimers();
        }

        // Nguoi dung da up may trong luc cho {@code start}: gui ngay, neu
        // khong dong ho se dung o 0 du may dang up.
        if (pendingFaceDown) {
            pendingFaceDown = false;
            if (result.getStatus() == com.doan.studyy.data.model.StudySessionStatus.WAITING
                    || result.getStatus() == com.doan.studyy.data.model.StudySessionStatus.PAUSED) {
                faceDown();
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
