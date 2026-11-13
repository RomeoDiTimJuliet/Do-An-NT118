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
 * Phat hien dien thoai dang **up xuong** (man hinh sat ban) hay **nhac len**.
 *
 * <p>Co che tinh gio hoc ngoai app la: nguoi dung up dien thoai xuong ban thi
 * bat dau tinh, nhac len thi tam dung. Cam bien la thu duy nhat biet duoc dieu
 * do ma khong bat nguoi dung bam nut.
 *
 * <h3>Cach nhan dien</h3>
 * <p>Detector chi dung gravity/accelerometer: man hinh phai huong xuong va
 * dien thoai phai dung yen lien tuc mot khoang ngan moi bat dau tinh. Khong
 * dung cam bien tien lai, vi cam bien nay khong phan anh nhat quan viec dat
 * may xuong ban tren cac firmware khac nhau.
 *
 * <p>Day la gioi han vat ly: mot dien thoai dang duoc cam rat yen co the giong
 * mot dien thoai nam tren ban. Detector uu tien hoat dong nhat quan tren moi
 * thiet bi, khong the phan biet tuyet doi hai truong hop chi bang sensor.
 *
 * <p>Callback **chi ban khi trang thai doi**, khong ban lien tuc: neu ban moi
 * su kien thi fragment se goi API moi lan dien thoai rung.
 *
 * <h3>Chong rung: phai hen gio, khong duoc "nuot" su kien</h3>
 * <p>Cam bien tien lai la cam bien **on-change**: chi ban su kien khi gia tri
 * doi. Vi vay khong the bo qua su kien roi cho su kien sau xac nhan — se khong
 * bao gio co su kien sau, va trang thai bi mat vinh vien. Thay vao do: khi
 * thay gia tri moi thi **hen gio** {@link #MIN_STATE_HOLD_MILLIS}; neu trong
 * khoang do cam bien bao lai gia tri cu thi huy hen, con khong thi moi ban.
 *
 * <p>Nguoi dung thay: che tay luot qua cam bien khong lam cat nho segment, ma
 * dat may xuong that thi van bat dau tinh gan nhu ngay.
 */
public final class FaceDownDetector implements SensorEventListener {

    private static final String TAG = "StudySensor";

    /** Nguoi nghe trang thai up/nhac. */
    public interface Listener {

        /** Dien thoai vua duoc up xuong va on dinh. */
        void onFaceDown();

        /** Dien thoai vua duoc nhac len hoac mat on dinh. */
        void onFaceUp();

        /**
         * Moi lan cam bien doc duoc gia tri — dung de hien chan doan tren man
         * hinh cho va de biet cam bien co hoat dong tren may that hay khong.
         *
         * <p>Mac dinh khong lam gi de lop nghe cu khong phai sua.
         */
        default void onReading(float value, float maxRange,
                               boolean covered, boolean fromProximity) {
        }
    }

    /** Z <= nguong nay thi coi la man hinh dang up (gan nam phang). */
    private static final float FACE_DOWN_Z = -9.0f;

    /** Z >= nguong nay thi coi la man hinh dang ngua. */
    private static final float FACE_UP_Z = 9.0f;

    /** Do lon toi thieu de loai doc gia tri khong hop le khi dang di chuyen. */
    private static final float MIN_GRAVITY_MAGNITUDE = 7.0f;

    /** Do lon toi da hop ly cua vector gia toc khi may dang dung yen. */
    private static final float MAX_RESTING_ACCELERATION = 11.0f;

    /** Sai lech toi da giua hai mau gia toc lien tiep khi may dang dung yen. */
    private static final float MAX_ACCELERATION_DELTA = 0.5f;

    /** Thoi gian gia toc phai on dinh truoc khi chap nhan trang thai up. */
    static final long MOTION_STABILITY_MILLIS = 1200L;


    /** Ket hop huong man hinh va trang thai dung yen. */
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
     * Trang thai moi phai giu it nhat bao lau moi duoc ban.
     *
     * <p>380ms: du de bo qua tieng "nhay" khi tay luot qua, van ngan hon phan
     * xa cua nguoi dung khi dat may xuong.
     */
    static final long MIN_STATE_HOLD_MILLIS = 380L;

    private final SensorManager sensorManager;
    @Nullable private final Sensor gravity;
    @Nullable private final Sensor accelerometer;
    @NonNull private final Listener listener;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /** Trang thai da ban gan nhat; null = chua xac dinh. */
    @Nullable private Boolean faceDown;

    private boolean started;

    /** Trang thai dang cho hen gio xac nhan; null = khong co. */
    @Nullable private Boolean scheduledState;

    /** Trang thai doc gan nhat cua gravity/accelerometer. */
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

    /** True khi may co it nhat mot cam bien dung duoc. */
    public boolean isAvailable() {
        return gravity != null || accelerometer != null;
    }

    /**
     * True khi detector co accelerometer de xac nhan dien thoai da dung yen.
     */
    public boolean usesMotionStability() {
        return accelerometer != null;
    }

    /**
     * Trang thai up/nhac gan nhat.
     *
     * <p>null = chua co su kien nao ke tu lan {@link #start()} gan nhat.
     */
    @Nullable
    public Boolean currentCoveredState() {
        return faceDown;
    }

    /** Dang lang nghe hay khong. */
    public boolean isStarted() {
        return started;
    }

    /**
     * Bat dau lang nghe. An toan khi goi nhieu lan.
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
     * Dang ky lai cam bien de buoc no bao lai trang thai hien tai.
     *
     * <p>Accelerometer la cam bien on-change: chi bao khi gia tri doi. Neu mot
     * su kien bi mat (tien trinh bi dong bang tren OEM), khong co gi bao lai
     * trang thai that. Dang ky lai dinh ky la cach re-sync trang thai ma khong
     * can goi API rieng cua OEM.
     *
     * <p>Khong dung {@link #stop()} + {@link #start()}: ham do xoa
     * {@code scheduledState} va {@code faceDown}, lam mat trang thai chong
     * rung dang cho.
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

    /** Dung lang nghe. */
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
        // Trang thai duoc dat lai de lan start sau bao lai dung su kien dau tien.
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
        // Khong can xu ly: chi doc gia tri tho.
    }

    /** True khi vector trong luc cho thay man hinh dang huong xuong mat ban. */
    static boolean isScreenDown(float x, float y, float z) {
        return z <= FACE_DOWN_Z && magnitude(x, y, z) >= MIN_GRAVITY_MAGNITUDE;
    }

    /** True khi man hinh dang ngua. */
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
     * Hen gio xac nhan trang thai moi.
     *
     * <p>Trang thai trung voi trang thai da ban thi huy hen: do la nhieu, khong
     * phai thay doi that.
     */
    private void schedule(boolean state) {

        Boolean current = faceDown;

        if (current != null && current == state) {
            // Cam bien bao lai trang thai cu: huy hen, khong ban gi.
            if (scheduledState != null) {
                mainHandler.removeCallbacks(confirmScheduled);
                scheduledState = null;
            }
            return;
        }

        if (scheduledState != null && scheduledState == state) {
            // Da hen cho dung trang thai nay roi: de hen chay, khong dat lai moc
            // (neu dat lai, cam bien on-change se khong bao lai va hen treo).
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
