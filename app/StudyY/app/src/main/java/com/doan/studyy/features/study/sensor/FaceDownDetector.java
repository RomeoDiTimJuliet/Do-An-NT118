package com.doan.studyy.features.study.sensor;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Phat hien dien thoai dang **up xuong** hay **nhac len**.
 *
 * <p>Co che tinh gio hoc ngoai app la: nguoi dung up dien thoai xuong ban thi
 * bat dau tinh, nhac len thi tam dung. Cam bien la thu duy nhat biet duoc dieu
 * do ma khong bat nguoi dung bam nut.
 *
 * <h3>Vi sao uu tien gia toc ke</h3>
 * <p>Khi may nam ngua (man hinh huong len), truc Z cua gia toc ke ~ +9.8; khi
 * up xuong ~ -9.8. Nguong -8 / +5 de lai khoang trong cho rung tay va vo may.
 *
 * <h3>Vi sao co cam bien tien lai (proximity) lam du phong</h3>
 * <p>Mot so may (nhat la may gia lap) khong co gia toc ke nhung co cam bien
 * tien lai: khi up xuong ban, cam bien bi che nen doc gia tri "gan". Neu khong
 * co cam bien nao, {@link #isAvailable()} tra false de UI hien nut bam tay.
 *
 * <p>Callback **chi ban khi trang thai doi**, khong ban lien tuc: neu ban moi
 * su kien thi fragment se goi API moi lan dien thoai rung.
 */
public final class FaceDownDetector implements SensorEventListener {

    /** Nguoi nghe trang thai up/nhac. */
    public interface Listener {
        /** Dien thoai vua duoc up xuong. */
        void onFaceDown();

        /** Dien thoai vua duoc nhac len. */
        void onFaceUp();
    }

    /** Z <= nguong nay thi coi la up xuong. */
    private static final float FACE_DOWN_Z = -8.0f;

    /** Z >= nguong nay thi coi la nhac len. */
    private static final float FACE_UP_Z = 5.0f;

    private final SensorManager sensorManager;
    @Nullable private final Sensor accelerometer;
    @Nullable private final Sensor proximity;
    @NonNull private final Listener listener;

    /** Trang thai hien tai; null = chua xac dinh (chua co su kien nao). */
    @Nullable private Boolean faceDown;
    private boolean started;

    public FaceDownDetector(@NonNull Context context, @NonNull Listener listener) {
        this.sensorManager =
                (SensorManager) context.getApplicationContext()
                        .getSystemService(Context.SENSOR_SERVICE);
        this.accelerometer = sensorManager == null
                ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        this.proximity = sensorManager == null
                ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        this.listener = listener;
    }

    /** True khi may co it nhat mot cam bien dung duoc. */
    public boolean isAvailable() {
        return accelerometer != null || proximity != null;
    }

    /** Dang lang nghe hay khong. */
    public boolean isStarted() {
        return started;
    }

    /**
     * Bat dau lang nghe. Goi tu {@code onResume}. An toan khi goi nhieu lan.
     *
     * <p>Chi dang ky **mot** cam bien: gia toc ke neu co, nguoc lai moi dung
     * cam bien tien lai. Neu dang ky ca hai, chung se chong nhau: dien thoai
     * nam up tren ban thi gia toc ke bao "up" con cam bien tien lai (khong bi
     * che) lai bao "nhac len", va trang thai nhay lien tuc.
     */
    public void start() {
        if (started || sensorManager == null) {
            return;
        }
        if (accelerometer != null) {
            sensorManager.registerListener(
                    this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
            started = true;
            return;
        }
        if (proximity != null) {
            sensorManager.registerListener(
                    this, proximity, SensorManager.SENSOR_DELAY_NORMAL);
            started = true;
        }
    }

    /** Dung lang nghe. Goi tu {@code onPause} de khong ton pin. */
    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        started = false;
        // Trang thai duoc dat lai de lan start sau bao lai dung su kien dau tien.
        faceDown = null;
    }

    @Override
    public void onSensorChanged(@NonNull SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            if (event.values.length < 3) {
                return;
            }
            float z = event.values[2];
            if (z <= FACE_DOWN_Z) {
                publish(true);
            } else if (z >= FACE_UP_Z) {
                publish(false);
            }
            return;
        }

        if (event.sensor.getType() == Sensor.TYPE_PROXIMITY) {
            if (event.values.length < 1) {
                return;
            }
            float distance = event.values[0];
            float max = event.sensor.getMaximumRange();
            // Cam bien tien lai: gia tri gan 0 / nho hon max = bi che = up xuong.
            boolean near = distance < Math.max(1.0f, max * 0.5f);
            publish(near);
        }
    }

    @Override
    public void onAccuracyChanged(@NonNull Sensor sensor, int accuracy) {
        // Khong can xu ly: chi doc gia tri tho.
    }

    private void publish(boolean isFaceDown) {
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
