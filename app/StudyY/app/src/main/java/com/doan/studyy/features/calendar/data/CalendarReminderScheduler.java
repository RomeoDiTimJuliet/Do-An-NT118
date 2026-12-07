package com.doan.studyy.features.calendar.data;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.doan.studyy.features.calendar.tracking.CalendarReminderReceiver;

import java.time.ZoneId;
import java.util.List;

/**
 * Đặt một báo thức duy nhất cho lần nhắc lịch gần nhất. Mỗi lần lịch đổi, máy khởi động lại hoặc
 * một lần nhắc vừa nổ thì tính lại. Dùng báo thức không chính xác tuyệt đối (không cần quyền
 * báo thức chính xác) nên có thể lệch vài phút khi máy ở chế độ tiết kiệm pin.
 */
public final class CalendarReminderScheduler {

    public static final String EXTRA_TRIGGER_MILLIS = "studyy_reminder_trigger";

    private CalendarReminderScheduler() {
    }

    public static void reschedule(@NonNull Context context) {
        Context app = context.getApplicationContext();
        AlarmManager alarms = app.getSystemService(AlarmManager.class);
        if (alarms == null) {
            return;
        }
        List<CalendarReminder.Due> due = CalendarReminder.nextDue(
                CalendarRepository.get(app).getAll(), System.currentTimeMillis(), ZoneId.systemDefault());
        if (due.isEmpty()) {
            alarms.cancel(pendingIntent(app, 0L));
            return;
        }
        long trigger = due.get(0).triggerMillis;
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pendingIntent(app, trigger));
    }

    @NonNull
    private static PendingIntent pendingIntent(@NonNull Context app, long triggerMillis) {
        Intent intent = new Intent(app, CalendarReminderReceiver.class)
                .putExtra(EXTRA_TRIGGER_MILLIS, triggerMillis);
        return PendingIntent.getBroadcast(app, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
