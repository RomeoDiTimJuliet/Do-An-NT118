package com.doan.studyy.features.notifications.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.features.study.tracking.StudyTrackingService;

/**
 * Cài đặt bật/tắt từng loại thông báo (màn "Cài đặt thông báo"). Mọi nơi phát thông báo phải hỏi
 * lớp này trước khi đăng; trước đây khóa chỉ được ghi mà không ai đọc nên tắt rồi vẫn báo.
 */
public final class NotificationPrefs {

    public static final String KEY_GROUP_MESSAGES = "notify_group_messages";
    public static final String KEY_CALLS = "notify_calls";
    public static final String KEY_SCHEDULE = "notify_schedule";
    public static final String KEY_FLASHCARD = "notify_flashcard";
    /** Mặc định tắt: chỉ chặn thông báo khi người dùng chủ động bật. */
    public static final String KEY_DND_WHEN_STUDYING = "notify_dnd_when_studying";
    public static final String KEY_STUDY_CHECKPOINT_MINUTES = "study_checkpoint_minutes";
    public static final String KEY_STUDY_CHECKPOINT_SOUND = "study_checkpoint_sound";

    private NotificationPrefs() {
    }

    @NonNull
    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(@NonNull Context context, @NonNull String key) {
        return prefs(context).getBoolean(key, true);
    }

    public static boolean isDndWhenStudying(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_DND_WHEN_STUDYING, false);
    }

    public static void setDndWhenStudying(@NonNull Context context, boolean on) {
        prefs(context).edit().putBoolean(KEY_DND_WHEN_STUDYING, on).apply();
    }

    public static int studyCheckpointMinutes(@NonNull Context context) {
        return Math.max(0, prefs(context).getInt(KEY_STUDY_CHECKPOINT_MINUTES, 0));
    }

    public static void setStudyCheckpointMinutes(@NonNull Context context, int minutes) {
        prefs(context).edit().putInt(KEY_STUDY_CHECKPOINT_MINUTES, Math.max(0, Math.min(1440, minutes))).apply();
    }

    public static boolean studyCheckpointSound(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_STUDY_CHECKPOINT_SOUND, true);
    }

    public static void setStudyCheckpointSound(@NonNull Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_STUDY_CHECKPOINT_SOUND, enabled).apply();
    }

    /** Khóa cài đặt ứng với loại thông báo đẩy; {@code null} nếu loại đó không có công tắc riêng. */
    @Nullable
    public static String keyForType(@Nullable String type) {
        if (type == null) {
            return null;
        }
        switch (type) {
            case "flashcard":
                return KEY_FLASHCARD;
            case "event":
            case "schedule":
                return KEY_SCHEDULE;
            default:
                return null;
        }
    }

    /** Quy tắc thuần để kiểm thử: hiện khi loại đó đang bật và không bị "không làm phiền khi tự học". */
    public static boolean shouldShow(boolean typeEnabled, boolean dndWhenStudying, boolean studyingNow) {
        return typeEnabled && !(dndWhenStudying && studyingNow);
    }

    /** {@code key == null}: loại không có công tắc riêng, chỉ chịu ảnh hưởng của "không làm phiền". */
    public static boolean allowed(@NonNull Context context, @Nullable String key) {
        boolean typeEnabled = key == null || isEnabled(context, key);
        return shouldShow(typeEnabled, isDndWhenStudying(context), StudyTrackingService.isRunning());
    }
}
