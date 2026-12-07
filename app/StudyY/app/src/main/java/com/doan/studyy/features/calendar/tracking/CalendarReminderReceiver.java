package com.doan.studyy.features.calendar.tracking;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.text.format.DateFormat;

import androidx.annotation.NonNull;

import com.doan.studyy.R;
import com.doan.studyy.features.calendar.data.CalendarReminder;
import com.doan.studyy.features.calendar.data.CalendarReminderScheduler;
import com.doan.studyy.features.calendar.data.CalendarRepository;
import com.doan.studyy.features.notifications.tracking.FireBaseMessagingService;
import com.doan.studyy.features.notifications.tracking.NotificationRouter;

import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/** Nhận báo thức nhắc lịch (và khởi động lại máy) rồi hiện thông báo + đặt lần nhắc kế tiếp. */
public class CalendarReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(@NonNull Context context, @NonNull Intent intent) {
        Context app = context.getApplicationContext();
        long trigger = intent.getLongExtra(CalendarReminderScheduler.EXTRA_TRIGGER_MILLIS, 0L);
        if (trigger > 0L) {
            // Tìm các lần nhắc có đúng giờ nhắc vừa nổ (tính từ ngay trước đó).
            for (CalendarReminder.Due due : CalendarReminder.nextDue(
                    CalendarRepository.get(app).getAll(), trigger - 1, ZoneId.systemDefault())) {
                if (due.triggerMillis != trigger) {
                    continue;
                }
                Map<String, String> data = new HashMap<>();
                data.put("type", NotificationRouter.TYPE_EVENT);
                data.put("title", due.event.getTitle());
                String time = DateFormat.getTimeFormat(app).format(new Date(due.event.getStartMillis()));
                data.put("time", app.getString(R.string.notif_calendar_reminder_time, time));
                FireBaseMessagingService.dispatchNotification(app, null, null, data);
            }
        }
        CalendarReminderScheduler.reschedule(app);
    }
}
