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

    /**
     * So lan gui {@code face-down}/{@code pick-up} (ke ca lan dau).
     *
     * <p>3 lan cach nhau {@link #SENSOR_RETRY_DELAY_MILLIS} đu de vuot mot
     * khoang mat song ngan khi dien thoai dang dat tren ban.
     */
    private static final int SENSOR_RETRY_ATTEMPTS = 3;

    private static final long SENSOR_RETRY_DELAY_MILLIS = 1_500L;

    private static volatile StudySessionController instance;

    private final StudyRepository repository;
    /** Chung hang doi voi tracker Flashcard / Luyen de / Hoc nhom de lenh toi server dung thu tu. */
    private final ExecutorService executor = StudySessionTracker.sharedExecutor();

    /** Dang giu cho so voi phien hoc nhom (server chi cho mot phien dang mo). */
    private boolean holdingGroup;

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

    /**
     * Nguoi dung bam ket thuc truoc khi request {@code start} xong.
     * Gui {@code end} ngay khi phien ve, neu khong phien WAITING se nam lai
     * tren server den khi job quet don.
     */
    private boolean pendingFinish;

    /**
     * The he cua luong hoc. Tang moi khi bat dau luong moi.
     *
     * <p>Chan ket qua cu ghi de len trang thai moi: vd nguoi dung ket thuc
     * phien, thoat ra, roi bat dau phien moi rat nhanh — response {@code end}
     * cua phien cu ve muon se day man hinh ve trang tong ket sai.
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
     *
     * <p>Xoa phien cu truoc khi gui request: phien cu da {@code COMPLETED}
     * nhung van nam trong LiveData, va man hinh "chuan bi" se nhin thay no roi
     * nhay sang trang tong ket cua phien truoc.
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
     *
     * <p>Phien da ket thuc thi bo qua: service co the con nhan su kien cam bien
     * trong khoang vai trăm mili giay truoc khi {@code stopService} co hieu luc,
     * va gui lenh cho phien da dong chi tao loi 4xx vo nghia.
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

    /** Bao server "nhac may len": tam dung, cong don thoi gian. */
    public void pickUp() {
        StudySession current = session.getValue();
        if (current == null || current.isFinished()) {
            return;
        }
        sendSensorCommand(current.getSessionId(), false, SENSOR_RETRY_ATTEMPTS);
    }

    /** Ket thuc phien va chot so giay. */
    public void finish() {
        StudySession current = session.getValue();
        if (current == null) {
            // Request start chua ve: nho lai de dong phien ngay khi co id.
            pendingFinish = true;
            return;
        }
        if (current.isFinished()) {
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

    /**
     * Quen phien da ket thuc khi roi han luong man hinh.
     *
     * <h3>Vi sao phai xoa</h3>
     * <p>Day la singleton song theo tien trinh. Phien {@code COMPLETED} nam lai
     * trong {@link #session}, nen lan sau vao luong hoc ngoai app (tu Timing,
     * hoac mo lai app) man hinh se doc thay phien cu va nhay thang toi trang
     * tong ket cua phien truoc — nguoi dung tuong minh vua hoc xong du chua bat
     * dau. Xoa luc thoat la duong chac chan nhat, khong phu thuoc thu tu
     * navigation.
     *
     * <p>Chi xoa khi phien da dong: dang co phien chay ma xoa se lam mat dong
     * ho va heartbeat cua phien that.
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
     * Gui {@code face-down}/{@code pick-up} co thu lai.
     *
     * <h3>Vi sao phai thu lai</h3>
     * <p>Hai lenh nay **di theo cap**: moi {@code face-down} phai co dung mot
     * {@code pick-up}. Mat mot lenh la hong so lieu, khong phai chi hien loi:
     * <ul>
     *   <li>{@code pick-up} that bai -> server van {@code STUDYING}, dong ho
     *       chay mai du nguoi dung da nhac may len.</li>
     *   <li>{@code face-down} that bai -> cam bien tien lai la cam bien
     *       on-change, no khong bao lai gia tri cu, nen nguoi dung phai nhac
     *       len roi che lai moi co tac dung — ho se tuong tinh nang hong.</li>
     * </ul>
     * <p>Loi mang tam thoi la chuyen thuong (dien thoai dang up xuong ban, song
     * yeu). Vi vay thu lai vai lan truoc khi bao loi.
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
     * Loi tam thoi co the thu lai.
     *
     * <p>Mang/timeout thi thu lai co y nghia; 401/404/409 thi khong — phien da
     * khong con hoac token sai, gui lai bao nhieu lan cung vay.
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
                // Heartbeat loi mang thi bo qua: lan sau thu lai. Chi bao loi
                // khi phien da bi server dong (401/404) de UI biet ma thoat.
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

        // Nguoi dung da up may trong luc cho {@code start}: gui ngay, neu
        // khong dong ho se dung o 0 du may dang up.
        if (pendingFaceDown) {
            pendingFaceDown = false;
            if (result.getStatus() == com.doan.studyy.data.model.StudySessionStatus.WAITING
                    || result.getStatus() == com.doan.studyy.data.model.StudySessionStatus.PAUSED) {
                faceDown();
            }
        }

        // Nguoi dung da bam ket thuc trong luc cho {@code start}: dong phien
        // ngay, neu khong phien WAITING nam lai tren server.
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
