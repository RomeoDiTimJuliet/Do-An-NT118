package com.doan.studyy.features.study.tracking;

import android.app.Activity;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Fallback tiet kiem pin khi OEM khong tat man hinh bang proximity wake lock.
 *
 * <p>Chi thay doi do sang cua cua so StudyY, khong can quyen WRITE_SETTINGS va
 * khong can can thiep vao do sang he thong cua ung dung khac. Khi cua so bi
 * huy, Android tu dong tra lai trang thai man hinh; khi phien tam dung/ket
 * thuc, ham {@link #restore(Activity)} tra lai gia tri cua cua so hien tai.
 */
public final class StudyScreenBrightness {

    private static final float DIM_BRIGHTNESS = 0.01f;

    private static final Map<Window, Float> ORIGINAL_BRIGHTNESS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Window, Boolean> ORIGINAL_KEEP_SCREEN_ON =
            Collections.synchronizedMap(new WeakHashMap<>());

    private StudyScreenBrightness() {
        throw new AssertionError("No instance for StudyScreenBrightness");
    }

    /** Ha do sang cua cua so StudyY xuong muc rat thap. */
    public static void dim(@NonNull Activity activity) {
        Window window = activity.getWindow();
        WindowManager.LayoutParams attributes = window.getAttributes();

        if (!ORIGINAL_BRIGHTNESS.containsKey(window)) {
            ORIGINAL_BRIGHTNESS.put(window, attributes.screenBrightness);
            ORIGINAL_KEEP_SCREEN_ON.put(window,
                    (attributes.flags & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0);
        }

        if (attributes.screenBrightness != DIM_BRIGHTNESS) {
            attributes.screenBrightness = DIM_BRIGHTNESS;
            window.setAttributes(attributes);
        }

        // Some OEMs freeze an app as soon as the display goes to sleep, even
        // when the app is a foreground service. Keep the display technically
        // awake and dim only this window so sensor callbacks remain alive on
        // every device. This avoids the OEM-specific proximity wake-lock path.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /** Khoi phuc do sang truoc khi vao phien hoc. */
    public static void restore(@NonNull Activity activity) {
        Window window = activity.getWindow();
        Float original = ORIGINAL_BRIGHTNESS.remove(window);
        Boolean originallyKeptOn = ORIGINAL_KEEP_SCREEN_ON.remove(window);
        if (original == null) {
            return;
        }

        WindowManager.LayoutParams attributes = window.getAttributes();
        attributes.screenBrightness = original;
        window.setAttributes(attributes);

        if (!Boolean.TRUE.equals(originallyKeptOn)) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }
}
