package com.doan.studyy.features.notifications.tracking;

import android.content.Context;
import android.os.PowerManager;

import androidx.annotation.NonNull;

/** Làm sáng màn hình vài giây khi có thông báo đến lúc máy đang tắt màn hình. */
public final class ScreenWake {

    private static final long HOLD_MS = 5_000L;

    private ScreenWake() {
    }

    @SuppressWarnings("deprecation")
    public static void wake(@NonNull Context context) {
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (power == null || power.isInteractive()) {
            return;
        }
        try {
            // Cờ SCREEN_BRIGHT đã cũ nhưng là cách duy nhất để một thông báo bật màn hình lên.
            power.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                            | PowerManager.ACQUIRE_CAUSES_WAKEUP
                            | PowerManager.ON_AFTER_RELEASE,
                    "studyy:notification").acquire(HOLD_MS);
        } catch (RuntimeException ignored) {
            // Máy từ chối thì thôi, thông báo vẫn hiện.
        }
    }
}
