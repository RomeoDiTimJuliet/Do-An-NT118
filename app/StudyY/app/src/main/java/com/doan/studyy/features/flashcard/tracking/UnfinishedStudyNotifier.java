package com.doan.studyy.features.flashcard.tracking;

import android.app.NotificationManager;
import android.content.Context;

import androidx.annotation.NonNull;

import com.doan.studyy.R;
import com.doan.studyy.features.notifications.tracking.FireBaseMessagingService;
import com.doan.studyy.features.notifications.tracking.NotificationRouter;

import java.util.HashMap;
import java.util.Map;

/**
 * Thông báo cục bộ "đang học dở" khi người dùng thoát khỏi màn học flashcard giữa chừng.
 * Dùng id cố định nên chỉ có một thông báo, và tự xoá khi người dùng quay lại học.
 */
public final class UnfinishedStudyNotifier {

    public static final int NOTIFICATION_ID = 9001;

    private UnfinishedStudyNotifier() {
    }

    /** Hiện ngay thông báo; {@code remaining <= 0} (đã học xong / chưa có thẻ) thì không làm gì. */
    public static void show(@NonNull Context context, long setId, int remaining) {
        if (setId <= 0L || remaining <= 0) {
            return;
        }
        Context app = context.getApplicationContext();
        Map<String, String> data = new HashMap<>();
        data.put("type", NotificationRouter.TYPE_FLASHCARD);
        data.put("setId", String.valueOf(setId));
        FireBaseMessagingService.dispatchNotification(
                app,
                app.getString(R.string.notif_unfinished_title),
                app.getResources().getQuantityString(R.plurals.notif_unfinished_body, remaining, remaining),
                data,
                NOTIFICATION_ID);
    }

    public static void cancel(@NonNull Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.cancel(NOTIFICATION_ID);
        }
    }
}
