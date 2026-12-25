package com.doan.studyy.features.study.sensor;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Phát hiện điện thoại đang **úp xuống** (màn hình sát bàn) hay **nhấc lên**.
 *
 * <p>Cơ chế tính giờ học ngoài app là: người dùng úp điện thoại xuống bàn thì
 * bắt đầu tính, nhấc lên thì tạm dừng. Cảm biến là thứ duy nhất biết được điều
 * đó mà không bắt người dùng bấm nút.
 *
 * <h3>Cách nhận diện</h3>
 * <p>Detector chỉ dùng gravity/accelerometer: màn hình phải hướng xuống và
 * điện thoại phải đứng yên liên tục một khoảng ngắn mới bắt đầu tính. Không
 * dùng cảm biến tiệm cận, vì cảm biến này không phản ánh nhất quán việc đặt
 * máy xuống bàn trên các firmware khác nhau.
 *
 * <p>Đây là giới hạn vật lý: một điện thoại đang được cầm rất yên có thể giống
 * một điện thoại nằm trên bàn. Detector ưu tiên hoạt động nhất quán trên mọi
 * thiết bị, không thể phân biệt tuyệt đối hai trường hợp chỉ bằng sensor.
 *
 * <p>Callback **chỉ bắn khi trạng thái đổi**, không bắn liên tục: nếu bắn mỗi
 * sự kiện thì fragment sẽ gọi API mỗi lần điện thoại rung.
 *
 * <h3>Chống rung: phải hẹn giờ, không được "nuốt" sự kiện</h3>
 * <p>Cảm biến tiệm cận là cảm biến **on-change**: chỉ bắn sự kiện khi giá trị
 * đổi. Vì vậy không thể bỏ qua sự kiện rồi chờ sự kiện sau xác nhận — sẽ không
 * bao giờ có sự kiện sau, và trạng thái bị mất vĩnh viễn. Thay vào đó: khi
 * thấy giá trị mới thì **hẹn giờ** {@link #MIN_STATE_HOLD_MILLIS}; nếu trong
 * khoảng đó cảm biến báo lại giá trị cũ thì hủy hẹn, còn không thì mới bắn.
 *
 * <p>Người dùng thấy: che tay lướt qua cảm biến không làm cắt nhỏ segment, mà
 * đặt máy xuống thật thì vẫn bắt đầu tính gần như ngay.
 */
public final class FaceDownDetector implements SensorEventListener {

    private static final String TAG = "StudySensor";

    /** Người nghe trạng thái úp/nhấc. */
    public interface Listener {

        /** Điện thoại vừa được úp xuống và ổn định. */
        void onFaceDown();

        /** Điện thoại vừa được nhấc lên hoặc mất ổn định. */
        void onFaceUp();

        /**
         * Mỗi lần cảm biến đọc được giá trị — dùng để hiện chẩn đoán trên màn
         * hình chờ và để biết cảm biến có hoạt động trên máy thật hay không.
         *
         * <p>Mặc định không làm gì để lớp nghe cũ không phải sửa.
         */
        default void onReading(float value, float maxRange,
                               boolean covered, boolean fromProximity) {
        }
    }

    /** Z <= ngưỡng này thì coi là màn hình đang úp (gần nằm phẳng). */
    private static final float FACE_DOWN_Z = -9.0f;

    /** Z >= ngưỡng này thì coi là màn hình đang ngửa. */
    private static final float FACE_UP_Z = 9.0f;

    /** Độ lớn tối thiểu để loại đọc giá trị không hợp lệ khi đang di chuyển. */
    private static final float MIN_GRAVITY_MAGNITUDE = 7.0f;

    /** Độ lớn tối đa hợp lý của vector gia tốc khi máy đang đứng yên. */
    private static final float MAX_RESTING_ACCELERATION = 11.0f;

    /** Sai lệch tối đa giữa hai mẫu gia tốc liên tiếp khi máy đang đứng yên. */
    private static final float MAX_ACCELERATION_DELTA = 0.5f;

    /** Thời gian gia tốc phải ổn định trước khi chấp nhận trạng thái úp. */
    static final long MOTION_STABILITY_MILLIS = 1200L;


    /** Kết hợp hướng màn hình và trạng thái đứng yên. */
    static boolean combineSignals(boolean orientationDown,
                                  boolean hasOrientation,
                                  boolean motionStable,
                                  boolean hasMotion) {
        if (!hasOrientation || !orientationDown) {
            return false;
        }
        return !hasMotion || motionStable;
    }


    /**
     * Trạng thái mới phải giữ ít nhất bao lâu mới được bắn.
     *
     * <p>380ms: đủ để bỏ qua tiếng "nháy" khi tay lướt qua, vẫn ngắn hơn phản
     * xạ của người dùng khi đặt máy xuống.
     */
    static final long MIN_STATE_HOLD_MILLIS = 380L;

    private final SensorManager sensorManager;
    @Nullable private final Sensor gravity;
    @Nullable private final Sensor accelerometer;
    @NonNull private final Listener listener;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Trạng thái đã bắn gần nhất; null = chưa xác định. */
    @Nullable private Boolean faceDown;

    private boolean started;

    /** Trạng thái đang chờ hẹn giờ xác nhận; null = không có. */
    @Nullable private Boolean scheduledState;

    /** Trạng thái đọc gần nhất của gravity/accelerometer. */
    private boolean orientationDown;
    private boolean orientationSeen;
    private boolean orientationRegistered;
    private boolean motionRegistered;
    private final MotionStability motion = new MotionStability();
    private boolean loggedOrientation;
    private boolean loggedMotion;

    private final Runnable confirmScheduled = new Runnable() {
        @Override
        public void run() {
            Boolean state = scheduledState;
            scheduledState = null;
            if (state != null) {
                deliver(state);
            }
        }
    };


    public FaceDownDetector(@NonNull Context context, @NonNull Listener listener) {
        this.sensorManager =
                (SensorManager) context.getApplicationContext()
                        .getSystemService(Context.SENSOR_SERVICE);
        this.gravity = sensorManager == null
                ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY);
        this.accelerometer = sensorManager == null
                ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        this.listener = listener;
    }

    /** True khi máy có ít nhất một cảm biến dùng được. */
    public boolean isAvailable() {
        return gravity != null || accelerometer != null;
    }

    /**
     * True khi detector có accelerometer để xác nhận điện thoại đã đứng yên.
     */
    public boolean usesMotionStability() {
        return accelerometer != null;
    }

    /**
     * Trạng thái úp/nhấc gần nhất.
     *
     * <p>null = chưa có sự kiện nào kể từ lần {@link #start()} gần nhất.
     */
    @Nullable
    public Boolean currentCoveredState() {
        return faceDown;
    }

    /** Đang lắng nghe hay không. */
    public boolean isStarted() {
        return started;
    }

    /**
     * Bắt đầu lắng nghe. An toàn khi gọi nhiều lần.
     */
    public void start() {
        if (started || sensorManager == null) {
            return;
        }
        registerSensors();
        started = orientationRegistered || motionRegistered;
        Log.i(TAG, "start orientationRegistered=" + orientationRegistered
                + " motionRegistered=" + motionRegistered
                + " orientation=" + describeSensor(gravity != null ? gravity : accelerometer)
                + " motion=" + describeSensor(accelerometer));
    }

    /**
     * Đăng ký lại cảm biến để buộc nó báo lại trạng thái hiện tại.
     *
     * <p>Accelerometer là cảm biến on-change: chỉ báo khi giá trị đổi. Nếu một
     * sự kiện bị mất (tiến trình bị đóng băng trên OEM), không có gì báo lại
     * trạng thái thật. Đăng ký lại định kỳ là cách re-sync trạng thái mà không
     * cần gọi API riêng của OEM.
     *
     * <p>Không dùng {@link #stop()} + {@link #start()}: hàm đó xóa
     * {@code scheduledState} và {@code faceDown}, làm mất trạng thái chống
     * rung đang chờ.
     */
    public void resync() {

        if (!started || sensorManager == null) {
            return;
        }

        sensorManager.unregisterListener(this);
        orientationSeen = false;
        motion.reset();
        mainHandler.removeCallbacks(confirmScheduled);
        scheduledState = null;
        loggedOrientation = false;
        loggedMotion = false;
        registerSensors();
    }

    /** Dừng lắng nghe. */
    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        mainHandler.removeCallbacks(confirmScheduled);
        scheduledState = null;
        started = false;
        orientationDown = false;
        orientationSeen = false;
        orientationRegistered = false;
        motionRegistered = false;
        motion.reset();
        loggedOrientation = false;
        loggedMotion = false;
        // Trạng thái được đặt lại để lần start sau báo lại đúng sự kiện đầu tiên.
        faceDown = null;
    }

    @Override
    public void onSensorChanged(@NonNull SensorEvent event) {
        if (event.sensor == accelerometer || (accelerometer == null && event.sensor == gravity)) {
            updateMotion(event);
        }

        Sensor orientationSensor = gravity != null ? gravity : accelerometer;
        if (event.sensor == orientationSensor) {
            updateOrientation(event);
        }
    }

    private void updateMotion(@NonNull SensorEvent event) {
        if (event.values.length < 3) {
            return;
        }

        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        boolean motionStable = motion.update(x, y, z, event.timestamp / 1_000_000L);

        if (!loggedMotion) {
            loggedMotion = true;
            Log.i(TAG, "first motion x=" + x + " y=" + y + " z=" + z
                    + " stable=" + motionStable);
        }
        scheduleCombined();
    }

    private void updateOrientation(@NonNull SensorEvent event) {
        if (event.values.length < 3) {
            return;
        }
        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        boolean down = isScreenDown(x, y, z);
        orientationDown = down;
        orientationSeen = true;
        if (!loggedOrientation) {
            loggedOrientation = true;
            Log.i(TAG, "first orientation x=" + x + " y=" + y
                    + " z=" + z + " down=" + down);
        }
        listener.onReading(z, 0f, down, false);
        scheduleCombined();
    }

    @Override
    public void onAccuracyChanged(@NonNull Sensor sensor, int accuracy) {
        // Không cần xử lý: chỉ đọc giá trị thô.
    }

    /** True khi vector trọng lực cho thấy màn hình đang hướng xuống mặt bàn. */
    static boolean isScreenDown(float x, float y, float z) {
        return z <= FACE_DOWN_Z && magnitude(x, y, z) >= MIN_GRAVITY_MAGNITUDE;
    }

    /** True khi màn hình đang ngửa. */
    static boolean isScreenUp(float x, float y, float z) {
        return z >= FACE_UP_Z && magnitude(x, y, z) >= MIN_GRAVITY_MAGNITUDE;
    }

    private static float magnitude(float x, float y, float z) {
        return (float) Math.sqrt(x * x + y * y + z * z);
    }

    private void registerSensors() {
        Sensor orientation = gravity != null ? gravity : accelerometer;
        orientationRegistered = orientation != null && sensorManager.registerListener(
                this, orientation, SensorManager.SENSOR_DELAY_GAME);
        if (accelerometer != null && accelerometer != orientation) {
            motionRegistered = sensorManager.registerListener(
                    this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        } else {
            motionRegistered = orientationRegistered;
        }
    }

    private void scheduleCombined() {
        if (orientationRegistered && !orientationSeen) {
            Log.d(TAG, "waiting for initial orientation value");
            return;
        }
        if (motionRegistered && !motion.hasSample()) {
            Log.d(TAG, "waiting for initial motion value");
            return;
        }
        schedule(combineSignals(orientationDown, orientationRegistered,
                motion.isStable(), motionRegistered));
    }

    /** Tracks movement against a fixed reference so gradual movement resets the timer. */
    static final class MotionStability {
        private boolean seen;
        private boolean stable;
        private long since;
        private float x, y, z;

        boolean update(float nx, float ny, float nz, long now) {
            float total = magnitude(nx, ny, nz);
            boolean valid = Float.isFinite(total) && total >= MIN_GRAVITY_MAGNITUDE
                    && total <= MAX_RESTING_ACCELERATION;
            if (!seen || !valid || now < since
                    || magnitude(nx - x, ny - y, nz - z) > MAX_ACCELERATION_DELTA) {
                seen = true;
                stable = false;
                since = now;
                x = nx;
                y = ny;
                z = nz;
            } else {
                stable = now - since >= MOTION_STABILITY_MILLIS;
            }
            return stable;
        }

        boolean hasSample() { return seen; }
        boolean isStable() { return stable; }
        void reset() { seen = false; stable = false; }
    }

    @NonNull
    private static String describeSensor(@Nullable Sensor sensor) {
        if (sensor == null) {
            return "none";
        }
        return sensor.getName() + " type=" + sensor.getType()
                + " max=" + sensor.getMaximumRange();
    }

    /**
     * Hẹn giờ xác nhận trạng thái mới.
     *
     * <p>Trạng thái trùng với trạng thái đã bắn thì hủy hẹn: đó là nhiễu, không
     * phải thay đổi thật.
     */
    private void schedule(boolean state) {

        Boolean current = faceDown;

        if (current != null && current == state) {
            // Cảm biến báo lại trạng thái cũ: hủy hẹn, không bắn gì.
            if (scheduledState != null) {
                mainHandler.removeCallbacks(confirmScheduled);
                scheduledState = null;
            }
            return;
        }

        if (scheduledState != null && scheduledState == state) {
            // Đã hẹn cho đúng trạng thái này rồi: để hẹn chạy, không đặt lại mốc
            // (nếu đặt lại, cảm biến on-change sẽ không báo lại và hẹn treo).
            return;
        }

        mainHandler.removeCallbacks(confirmScheduled);
        scheduledState = state;
        mainHandler.postDelayed(confirmScheduled, MIN_STATE_HOLD_MILLIS);
    }

    private void deliver(boolean isFaceDown) {

        Boolean current = faceDown;

        if (current != null && current == isFaceDown) {
            return;
        }

        faceDown = isFaceDown;

        if (isFaceDown) {
            listener.onFaceDown();
        } else {
            listener.onFaceUp();
        }
    }
}
