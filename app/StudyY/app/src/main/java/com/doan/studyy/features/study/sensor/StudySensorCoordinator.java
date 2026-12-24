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
 * Giữ cảm biến sống **ngoài vòng đời Fragment** trong suốt phiên học.
 *
 * <h3>Lỗi đã xảy ra trên máy thật</h3>
 * <p>Bốn màn hình của luồng học ngoài app đều đăng ký cảm biến trong
 * {@code onResume} và hủy trong {@code onPause}. Nhưng khi màn hình tắt,
 * activity bị đẩy xuống background, {@code onPause} hủy đăng ký cảm biến,
 * và từ đó **không còn gì biết máy đã được nhấc lên**.
 *
 * <h3>Cách sửa</h3>
 * <p>Đối tượng này sống trong {@code StudyTrackingService} (foreground service
 * + partial wake lock), không phụ thuộc Fragment. Nó lắng nghe cảm biến và tự
 * gọi {@code face-down}/{@code pick-up} lên {@link StudySessionController}.
 * Fragment chỉ còn hiển thị trạng thái và điều hướng.
 *
 * <p>Vòng đời gắn với **phiên học**, không phải màn hình: bắt đầu khi vào
 * luồng học ngoài app, dừng khi phiên kết thúc hoặc người dùng thoát hẳn.
 *
 * <h3>Vì sao không lọc "đoạn quá ngắn"</h3>
 * <p>Ban đầu có ý định bỏ qua đoạn ngắn hơn 1 giây để segment không bị cắt
 * vụn. Nhưng {@code face-down} đã gửi lên server trước đó, nên bỏ qua
 * {@code pick-up} sẽ để phiên **kẹt ở STUDYING vĩnh viễn** — đồng hồ chạy mãi
 * dù người dùng đã nhấc máy. Chống rung đã nằm ở
 * {@link FaceDownDetector#MIN_STATE_HOLD_MILLIS}, nên mỗi cặp lệnh gửi đi đều
 * là thay đổi thật.
 */
public final class StudySensorCoordinator {

    private static final String TAG = "StudySensor";

    /** Chu kỳ đối chiếu trạng thái cảm biến với server. */
    private static final long RESYNC_INTERVAL_MILLIS = 60_000L;

    private static volatile StudySensorCoordinator instance;

    @NonNull private final StudySessionController controller;

    @Nullable private FaceDownDetector detector;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private boolean started;

    /**
     * Quyết định gửi face-down/pick-up, tách riêng để test được trên JVM.
     */
    private final CoverStateTracker tracker = new CoverStateTracker();

    /**
     * Chu kỳ đối chiếu trạng thái cảm biến với trạng thái server.
     *
     * <p>Chu kỳ đối chiếu trạng thái cảm biến với server.
     *
     * <p>Accelerometer trên một số máy (vivo, oppo...) bị đóng băng khi màn hình
     * tắt. Khi một sự kiện bị mất, không có gì báo lại: đồng hồ có thể chạy mãi
     * dù máy đã được nhấc lên, hoặc đứng mãi dù máy đang úp — cả hai đều làm sai
     * số giờ học mà người dùng không biết.
     *
     * <p>Mỗi lần chạy: đăng ký lại cảm biến rồi so trạng thái server với trạng thái
     * vừa đọc. Lệch thì gửi lại lệnh — server idempotent nên gửi lại vô hại.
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

    /** Dùng cho test. */
    public static void setInstanceForTest(@Nullable StudySensorCoordinator coordinator) {
        instance = coordinator;
    }

    /**
     * True khi máy có cảm biến dùng được để biết máy đã úp xuống.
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
     * True khi lần đọc cảm biến gần nhất báo "úp xuống".
     *
     * <p>UI dùng cờ này để hiện trạng thái thật thay vì đoán theo status của
     * phiên (hai thứ có thể lệch nhau trong vài trăm mili giây).
     */
    public boolean isCovered() {
        return tracker.isCovered();
    }

    /**
     * Bắt đầu theo dõi cảm biến cho phiên hiện tại.
     *
     * <p>Idempotent: gọi lại không đăng ký thêm.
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
                // Log mỗi lần đọc: đây là bằng chứng duy nhất cho biết cảm biến
                // có hoạt động trên máy thật hay không (xem logcat tag
                // StudySensor khi kiểm chứng).
                Log.d(TAG, (fromProximity ? "proximity=" : "orientation=") + value
                        + " max=" + maxRange + " covered=" + covered
                        + " fromProximity=" + fromProximity);
            }
        });

        started = true;

        if (!detector.isAvailable()) {
            Log.w(TAG, "máy không có cảm biến tiệm cận lẫn gia tốc kế");
            return;
        }

        detector.start();
        Log.d(TAG, "bắt đầu theo dõi hướng và độ ổn định chuyển động"
                + (detector.usesMotionStability()
                ? " (accelerometer)" : " (orientation)"));

        // Đồng bộ định kỳ: xem {@link #resyncTask}.
        mainHandler.postDelayed(resyncTask, RESYNC_INTERVAL_MILLIS);
    }

    /**
     * Dừng theo dõi khi phiên kết thúc hoặc người dùng thoát hẳn luồng.
     *
     * <p>**Không** gọi từ {@code onPause} của Fragment: đó chính là lỗi cũ.
     */
    public void stop() {

        // Đang báo "úp xuống" mà dừng theo dõi: phải đóng segment trước khi quên
        // trạng thái. Nếu không, server vẫn STUDYING và đồng hồ chạy mãi —
        // đúng bất biến mà {@link CoverStateTracker} bảo vệ.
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
        Log.d(TAG, "dừng theo dõi cảm biến");
    }

    /**
     * Đối chiếu trạng thái server với trạng thái cảm biến đã báo gần nhất.
     *
     * <p>Lệch nghĩa là một trong hai lệnh {@code face-down}/{@code pick-up}
     * không đến được server (mất sóng đúng lúc đặt máy xuống bàn). Gửi lại
     * đúng lệnh còn thiếu; server idempotent nên không tạo segment trùng.
     *
     * <p>Chỉ chạy mỗi {@link #RESYNC_INTERVAL_MILLIS} giây, nên không tạo vòng
     * mạng lặp trong khoảng thời gian server đang xử lý lệnh trước.
     */
    private void reconcileWithServer() {

        StudySession session = controller.currentSession();

        // Không có phiên hoặc phiên đã đóng: không còn gì để đồng bộ, và gửi
        // lệnh lúc này chỉ tạo lỗi 4xx vô nghĩa.
        if (session == null || session.isFinished()) {
            return;
        }

        boolean serverCounting = session.getStatus().isCounting();
        boolean weReportedCovered = tracker.isCovered();

        if (serverCounting == weReportedCovered) {
            return;
        }

        Log.w(TAG, "lệch trạng thái: cảm biến báo covered=" + weReportedCovered
                + " nhưng server là " + session.getStatus() + " - gui lai");

        if (weReportedCovered) {
            controller.faceDown();
        } else {
            controller.pickUp();
        }
    }

    /**
     * Chuyển trạng thái cảm biến thành lệnh cho server.
     *
     * <p>Phần quyết định nằm ở {@link CoverStateTracker} để test được trên JVM;
     * ở đây chỉ còn nối vào controller thật và ghi log chẩn đoán.
     */
    private void handleCovered(boolean covered) {

        boolean sent = tracker.update(covered, new CoverStateTracker.Sink() {
            @Override
            public void faceDown() {
                controller.faceDown();
                Log.d(TAG, "bắt đầu tính giờ (úp xuống và ổn định)");
            }

            @Override
            public void pickUp() {
                controller.pickUp();
                Log.d(TAG, "tạm dừng tính giờ (nhấc lên hoặc mất ổn định)");
            }
        });

        if (!sent) {
            Log.d(TAG, "cảm biến " + covered + " nhưng không đổi trạng thái");
        }
    }
}
