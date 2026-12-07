package com.doan.studyy.features.notifications.tracking;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.doan.studyy.R;

/** Kiểm tra thiết bị đã bật thông báo cho app chưa khi vào Trang chủ, và hướng dẫn bật. */
public final class NotificationAccess {

    private static boolean promptedThisLaunch;

    private NotificationAccess() {
    }

    /** Chỉ hỏi khi chưa bật và chưa hỏi trong lần mở app này (không làm phiền mỗi lần về Trang chủ). */
    public static boolean shouldPrompt(boolean enabled, boolean alreadyPrompted) {
        return !enabled && !alreadyPrompted;
    }

    public static boolean isEnabled(@NonNull Context context) {
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Gọi ở onResume của Trang chủ. {@code launcher} xin quyền POST_NOTIFICATIONS (Android 13+). */
    public static void check(@NonNull Fragment fragment, @NonNull ActivityResultLauncher<String> launcher) {
        Context context = fragment.getContext();
        if (context == null || !shouldPrompt(isEnabled(context), promptedThisLaunch)) {
            return;
        }
        promptedThisLaunch = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS);
            return;
        }
        showDialog(fragment);
    }

    /** Sau khi hộp thoại xin quyền của hệ thống đóng. */
    public static void afterPermissionResult(@NonNull Fragment fragment) {
        Context context = fragment.getContext();
        if (context != null && !isEnabled(context)) {
            showDialog(fragment);
        }
    }

    private static void showDialog(@NonNull Fragment fragment) {
        if (!fragment.isAdded()) {
            return;
        }
        Context context = fragment.requireContext();
        new AlertDialog.Builder(context)
                .setTitle(R.string.notif_permission_title)
                .setMessage(R.string.notif_permission_message)
                .setNegativeButton(R.string.notif_permission_later, null)
                .setPositiveButton(R.string.notif_permission_open, (d, w) -> openSettings(context))
                .show();
    }

    private static void openSettings(@NonNull Context context) {
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (RuntimeException e) {
            context.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.fromParts("package", context.getPackageName(), null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }
}
