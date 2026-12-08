package com.doan.studyy.features.notifications.tracking;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.NonNull;

import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.features.notifications.data.NotificationPrefs;

/**
 * Bật chế độ "Không làm phiền" của hệ thống (chỉ cho phép ngoại lệ ưu tiên) trong lúc đang tự học
 * ngoài app, rồi trả về như cũ khi hết phiên. Cần người dùng cấp quyền "Truy cập Không làm phiền";
 * chưa cấp thì chỉ áp dụng chặn thông báo bên trong app.
 */
public final class StudyDnd {

    private static final String TAG = "StudyDnd";
    /** Có khóa này nghĩa là chính app đã đổi chế độ và phải trả lại. */
    private static final String KEY_APPLIED = "study_dnd_applied";

    private StudyDnd() {
    }

    public static boolean hasPolicyAccess(@NonNull Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        return manager != null && manager.isNotificationPolicyAccessGranted();
    }

    /** Mở màn hệ thống để người dùng cấp quyền "Không làm phiền" cho app. */
    public static void openPolicyAccessSettings(@NonNull Context context) {
        Intent intent = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (RuntimeException e) {
            context.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.fromParts("package", context.getPackageName(), null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }

    /** Gọi khi phiên tự học bắt đầu. Chỉ đổi khi người dùng bật tính năng, đã cấp quyền và máy đang ở chế độ thường. */
    public static void enter(@NonNull Context context) {
        Context app = context.getApplicationContext();
        if (!NotificationPrefs.isDndWhenStudying(app) || !hasPolicyAccess(app)) {
            return;
        }
        NotificationManager manager = app.getSystemService(NotificationManager.class);
        if (manager == null
                || manager.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL) {
            return;
        }
        try {
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
            app.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE)
                    .edit().putBoolean(KEY_APPLIED, true).apply();
        } catch (RuntimeException e) {
            Log.w(TAG, "Không bật được Không làm phiền", e);
        }
    }

    /** Gọi khi phiên kết thúc hoặc app khởi động lại mà không còn phiên. An toàn khi gọi nhiều lần. */
    public static void exit(@NonNull Context context) {
        Context app = context.getApplicationContext();
        android.content.SharedPreferences prefs =
                app.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_APPLIED, false)) {
            return;
        }
        prefs.edit().remove(KEY_APPLIED).apply();
        NotificationManager manager = app.getSystemService(NotificationManager.class);
        // Người dùng đã tự đổi sang chế độ khác thì không đụng vào.
        if (manager == null || !hasPolicyAccess(app)
                || manager.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_PRIORITY) {
            return;
        }
        try {
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
        } catch (RuntimeException e) {
            Log.w(TAG, "Không trả lại được chế độ thông báo", e);
        }
    }
}
