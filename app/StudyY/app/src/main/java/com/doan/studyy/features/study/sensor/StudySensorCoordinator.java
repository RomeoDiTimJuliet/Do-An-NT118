package com.doan.studyy.features.study.sensor;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Giu cam bien song **ngoai vong doi Fragment** trong suot phien hoc.
 *
 * <h3>Loi da xay ra tren may that</h3>
 * <p>Bon man hinh cua luong hoc ngoai app deu dang ky cam bien trong
 * {@code onResume} va huy trong {@code onPause}. Nhung khi man hinh tat,
 * activity bi day xuong background, {@code onPause} huy dang ky cam bien,
 * va tu do **khong con gi biet may da duoc nhac len**.
 *
 * <h3>Cach sua</h3>
 * <p>Doi tuong nay song trong {@code StudyTrackingService} (foreground service
 * + partial wake lock), khong phu thuoc Fragment. No lang nghe cam bien va tu
 * goi {@code face-down}/{@code pick-up} len {@link StudySessionController}.
 * Fragment chi con hien thi trang thai va dieu huong.
 *
 * <p>Vong doi gan voi **phien hoc**, khong phai man hinh: bat dau khi vao
 * luong hoc ngoai app, dung khi phien ket thuc hoac nguoi dung thoat han.
 *
 * <h3>Vi sao khong loc "doan qua ngan"</h3>
 * <p>Ban dau co y dinh bo qua doan ngan hon 1 giay de segment khong bi cat
 * vun. Nhung {@code face-down} da gui len server truoc do, nen bo qua
 * {@code pick-up} se de phien **ket o STUDYING vinh vien** — dong ho chay mai
 * du nguoi dung da nhac may. Chong rung da nam o
 * {@link FaceDownDetector#MIN_STATE_HOLD_MILLIS}, nen moi cap lenh gui di deu
 * la thay doi that.
 */
public final class StudySensorCoordinator {

    private static final String TAG = "StudySensor";

    /** Chu ky doi chieu trang thai cam bien voi server. */
    private static final long RESYNC_INTERVAL_MILLIS = 60_000L;

    private static volatile StudySensorCoordinator instance;

    @NonNull private final StudySessionController controller;

    @Nullable private FaceDownDetector detector;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private boolean started;

    /**
     * Quyet dinh gui face-down/pick-up, tach rieng de test duoc tren JVM.
     */
    private final CoverStateTracker tracker = new CoverStateTracker();

    /**
     * Chu ky doi chieu trang thai cam bien voi trang thai server.
     *
     * <p>Chu ky doi chieu trang thai cam bien voi server.
     *
     * <p>Accelerometer tren mot so may (vivo, oppo...) bi dong bang khi man hinh
     * tat. Khi mot su kien bi mat, khong co gi bao lai: dong ho co the chay mai
     * du may da duoc nhac len, hoac dung mai du may dang up — ca hai deu lam sai
     * so gio hoc ma nguoi dung khong biet.
     *
     * <p>Moi lan chay: dang ky lai cam bien roi so trang thai server voi trang thai
     * vua doc. Lech thi gui lai lenh — server idempotent nen gui lai vo hai.
     */
    private final Runnable resyncTask = new Runnable() {
        @Override
        public void run() {

            if (!started) {
                return;
            }

            reconcileWithServer();

            if (detector != null) {
                detector.resync();
            }

            mainHandler.postDelayed(this, RESYNC_INTERVAL_MILLIS);
        }
    };

    private StudySensorCoordinator(@NonNull StudySessionController controller) {
        this.controller = controller;
    }

    @NonNull
    public static StudySensorCoordinator get() {
        StudySensorCoordinator current = instance;
        if (current == null) {
            synchronized (StudySensorCoordinator.class) {
                current = instance;
                if (current == null) {
                    current = new StudySensorCoordinator(StudySessionController.get());
                    instance = current;
                }
            }
        }
        return current;
    }

    /** Dung cho test. */
    public static void setInstanceForTest(@Nullable StudySensorCoordinator coordinator) {
        instance = coordinator;
    }

    /**
     * True khi may co cam bien dung duoc de biet may da up xuong.
     */
    public static boolean hasCoverSensor(@NonNull Context context) {

        SensorManager manager =
                (SensorManager) context.getApplicationContext()
                        .getSystemService(Context.SENSOR_SERVICE);

        if (manager == null) {
            return false;
        }

        return manager.getDefaultSensor(Sensor.TYPE_GRAVITY) != null
                || manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null;
    }

    public boolean isStarted() {
        return started;
    }

    /**
     * True khi lan doc cam bien gan nhat bao "up xuong".
     *
     * <p>UI dung co nay de hien trang thai that thay vi doan theo status cua
     * phien (hai thu co the lech nhau trong vai trăm mili giay).
     */
    public boolean isCovered() {
        return tracker.isCovered();
    }

    /**
     * Bat dau theo doi cam bien cho phien hien tai.
     *
     * <p>Idempotent: goi lai khong dang ky them.
     */
    public void start(@NonNull Context context) {

        if (started) {
            return;
        }

        detector = new FaceDownDetector(context, new FaceDownDetector.Listener() {

            @Override
            public void onFaceDown() {
                handleCovered(true);
            }

            @Override
            public void onFaceUp() {
                handleCovered(false);
            }

            @Override
            public void onReading(float value, float maxRange,
                                  boolean covered, boolean fromProximity) {
                // Log moi lan doc: day la bang chung duy nhat cho biet cam bien
                // co hoat dong tren may that hay khong (xem logcat tag
                // StudySensor khi kiem chung).
                Log.d(TAG, (fromProximity ? "proximity=" : "orientation=") + value
                        + " max=" + maxRange + " covered=" + covered
                        + " fromProximity=" + fromProximity);
            }
        });

        started = true;

        if (!detector.isAvailable()) {
            Log.w(TAG, "may khong co cam bien tien lai lan gia toc ke");
            return;
        }

        detector.start();
        Log.d(TAG, "bat dau theo doi huong va do on dinh chuyen dong"
                + (detector.usesMotionStability()
                ? " (accelerometer)" : " (orientation)"));

        // Dong bo dinh ky: xem {@link #resyncTask}.
        mainHandler.postDelayed(resyncTask, RESYNC_INTERVAL_MILLIS);
    }

    /**
     * Dung theo doi khi phien ket thuc hoac nguoi dung thoat han luong.
     *
     * <p>**Khong** goi tu {@code onPause} cua Fragment: do chinh la loi cu.
     */
    public void stop() {

        // Dang bao "up xuong" ma dung theo doi: phai dong segment truoc khi quen
        // trang thai. Neu khong, server van STUDYING va dong ho chay mai —
        // dung bat bien ma {@link CoverStateTracker} bao ve.
        if (started && tracker.isCovered()) {
            controller.pickUp();
        }

        if (detector != null) {
            detector.stop();
            detector = null;
        }
        mainHandler.removeCallbacksAndMessages(null);
        tracker.reset();
        started = false;
        Log.d(TAG, "dung theo doi cam bien");
    }

    /**
     * Doi chieu trang thai server voi trang thai cam bien da bao gan nhat.
     *
     * <p>Lech nghia la mot trong hai lenh {@code face-down}/{@code pick-up}
     * khong den duoc server (mat song dung luc dat may xuong ban). Gui lai
     * dung lenh con thieu; server idempotent nen khong tao segment trung.
     *
     * <p>Chi chay moi {@link #RESYNC_INTERVAL_MILLIS} giay, nen khong tao vong
     * mang lap trong khoang thoi gian server dang xu ly lenh truoc.
     */
    private void reconcileWithServer() {

        StudySession session = controller.currentSession();

        // Khong co phien hoac phien da dong: khong con gi de dong bo, va gui
        // lenh luc nay chi tao loi 4xx vo nghia.
        if (session == null || session.isFinished()) {
            return;
        }

        boolean serverCounting = session.getStatus().isCounting();
        boolean weReportedCovered = tracker.isCovered();

        if (serverCounting == weReportedCovered) {
            return;
        }

        Log.w(TAG, "lech trang thai: cam bien bao covered=" + weReportedCovered
                + " nhung server la " + session.getStatus() + " - gui lai");

        if (weReportedCovered) {
            controller.faceDown();
        } else {
            controller.pickUp();
        }
    }

    /**
     * Chuyen trang thai cam bien thanh lenh cho server.
     *
     * <p>Phan quyet dinh nam o {@link CoverStateTracker} de test duoc tren JVM;
     * o day chi con noi vao controller that va ghi log chan doan.
     */
    private void handleCovered(boolean covered) {

        boolean sent = tracker.update(covered, new CoverStateTracker.Sink() {
            @Override
            public void faceDown() {
                controller.faceDown();
                Log.d(TAG, "bat dau tinh gio (up xuong va on dinh)");
            }

            @Override
            public void pickUp() {
                controller.pickUp();
                Log.d(TAG, "tam dung tinh gio (nhac len hoac mat on dinh)");
            }
        });

        if (!sent) {
            Log.d(TAG, "cam bien " + covered + " nhung khong doi trang thai");
        }
    }
}
