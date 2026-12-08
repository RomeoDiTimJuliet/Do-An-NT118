package com.doan.studyy.features.notifications.tracking;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.doan.studyy.MainActivity;
import com.doan.studyy.R;
import com.doan.studyy.StudyYApplication;
import com.doan.studyy.data.local.pref.SessionManager;
import com.doan.studyy.features.notifications.data.NotificationHistory;
import com.doan.studyy.features.notifications.data.NotificationPrefs;

import java.util.Map;

/**
 * Hiện / gỡ thông báo tin nhắn nhóm và phòng họp theo tin đẩy của Group service, đồng thời ghi
 * vào danh sách ở màn Thông báo. Tin huỷ (thu hồi, hết người trong phòng) gỡ cả hai nơi.
 */
public final class GroupNotificationHandler {

    public static final String EXTRA_GROUP_ID = "studyy_notif_group_id";
    public static final String EXTRA_GROUP_TARGET = "studyy_notif_group_target";
    public static final String TARGET_DETAILS = "details";
    public static final String TARGET_CHAT = "chat";

    public static final String KIND_CALL = "call";
    public static final String KIND_MESSAGE = "message";
    public static final String KIND_BAN = "ban";

    private static final String TAG = "GroupNotification";

    /** Nhóm có màn chat đang mở: tin của nhóm đó không cần hiện thông báo. */
    private static volatile long activeChatGroupId;

    private GroupNotificationHandler() {
    }

    public static void setActiveChat(long groupId) {
        activeChatGroupId = groupId;
    }

    public static String callKey(long groupId) {
        return "call:" + groupId;
    }

    public static String messageKey(long groupId, long messageId) {
        return "msg:" + groupId + ":" + messageId;
    }

    /** @return true nếu đây là tin của nhóm (đã xử lý xong), false để chỗ khác xử lý tiếp. */
    public static boolean handle(@NonNull Context context, @Nullable Map<String, String> data) {
        String type = data == null ? null : data.get("type");
        if (!GroupPush.isGroupType(type)) {
            return false;
        }
        Context app = context.getApplicationContext();
        // Đã đăng xuất thì không hiện gì của tài khoản cũ.
        if (!SessionManager.get().isLoggedIn()) {
            return true;
        }
        long groupId = GroupPush.groupId(data);
        if (groupId <= 0L) {
            return true;
        }
        switch (type) {
            case GroupPush.TYPE_CALL_CANCEL:
                cancel(app, GroupPush.callNotificationId(groupId), callKey(groupId));
                break;
            case GroupPush.TYPE_MESSAGE_CANCEL: {
                long messageId = GroupPush.messageId(data);
                cancel(app, GroupPush.messageNotificationId(groupId, messageId),
                        messageKey(groupId, messageId));
                break;
            }
            case GroupPush.TYPE_CALL:
                showCall(app, groupId, data);
                break;
            case GroupPush.TYPE_MESSAGE:
                showMessage(app, groupId, data);
                break;
            case GroupPush.TYPE_BLOCKED:
                showBlocked(app, groupId, data);
                break;
            default:
                break;
        }
        return true;
    }

    private static void showCall(Context app, long groupId, Map<String, String> data) {
        String groupName = data.get("groupName");
        String title = app.getString(R.string.notif_group_call_title);
        String body = GroupPush.callBody(groupName, GroupPush.count(data));
        remember(app, callKey(groupId), KIND_CALL, groupId, title, body);
        if (!NotificationPrefs.allowed(app, NotificationPrefs.KEY_CALLS)) {
            return;
        }
        post(app, GroupPush.callNotificationId(groupId), groupId, TARGET_DETAILS, title, body, true);
    }

    private static void showBlocked(Context app, long groupId, Map<String, String> data) {
        String groupName = data.get("groupName");
        String name = groupName == null ? "" : groupName.trim();
        String title = app.getString(R.string.notif_group_blocked_title);
        String body = app.getString(R.string.notif_group_blocked_body, name);
        remember(app, "ban:" + groupId, KIND_BAN, groupId, title, body);
        post(app, GroupPush.callNotificationId(groupId), groupId, TARGET_DETAILS, title, body, false);
        // Đang ở trong nhóm / cuộc họp đó thì đưa ra màn hình bị chặn ngay.
        com.doan.studyy.features.ban.BanCoordinator.groupBanned(groupId, name);
    }

    private static void showMessage(Context app, long groupId, Map<String, String> data) {
        long messageId = GroupPush.messageId(data);
        if (messageId <= 0L) {
            return;
        }
        String groupName = data.get("groupName");
        String title = groupName == null || groupName.trim().isEmpty() ? "Tin nhắn nhóm" : groupName.trim();
        String body = GroupPush.messageBody(data.get("senderName"), data.get("body"));
        if (activeChatGroupId == groupId) {
            return;
        }
        remember(app, messageKey(groupId, messageId), KIND_MESSAGE, groupId, title, body);
        if (!NotificationPrefs.allowed(app, NotificationPrefs.KEY_GROUP_MESSAGES)) {
            return;
        }
        post(app, GroupPush.messageNotificationId(groupId, messageId), groupId, TARGET_CHAT,
                title, body, false);
    }

    private static void remember(Context app, String key, String kind, long groupId,
                                 String title, String body) {
        NotificationHistory.Entry entry = new NotificationHistory.Entry();
        entry.key = key;
        entry.kind = kind;
        entry.groupId = groupId;
        entry.title = title;
        entry.body = body;
        entry.timeMillis = System.currentTimeMillis();
        NotificationHistory.put(app, entry);
    }

    private static void cancel(Context app, int notificationId, String historyKey) {
        NotificationManager manager = app.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.cancel(notificationId);
        }
        NotificationHistory.remove(app, historyKey);
    }

    private static void post(Context app, int id, long groupId, String target,
                             String title, String body, boolean alertOnce) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "POST_NOTIFICATIONS chưa được cấp; chỉ ghi vào màn Thông báo");
            return;
        }
        StudyYApplication.createNotificationChannels(app);

        Intent intent = new Intent(app, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_GROUP_ID, groupId)
                .putExtra(EXTRA_GROUP_TARGET, target);
        PendingIntent pending = PendingIntent.getActivity(app, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(app, StudyYApplication.CHANNEL_ID_GROUP)
                .setSmallIcon(R.drawable.ic_studyy_logo)
                .setColor(ContextCompat.getColor(app, R.color.study_bg))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setOnlyAlertOnce(alertOnce)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(alertOnce ? NotificationCompat.CATEGORY_CALL : NotificationCompat.CATEGORY_MESSAGE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(pending)
                .build();
        NotificationManager manager = app.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        try {
            manager.notify(id, notification);
            ScreenWake.wake(app);
        } catch (RuntimeException e) {
            Log.w(TAG, "Không đăng được thông báo", e);
        }
    }
}
