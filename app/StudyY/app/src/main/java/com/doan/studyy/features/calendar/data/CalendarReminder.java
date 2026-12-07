package com.doan.studyy.features.calendar.data;

import androidx.annotation.NonNull;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** Tính lần nhắc lịch kế tiếp (thuần Java, không phụ thuộc Android). */
public final class CalendarReminder {

    /** Cửa sổ tìm lần diễn ra kế tiếp của sự kiện lặp / chọn ngày cụ thể. */
    private static final int LOOKAHEAD_DAYS = 400;

    /** Một lần nhắc: bản sao sự kiện đã đổi sang đúng ngày diễn ra và giờ cần nhắc. */
    public static final class Due {
        public final CalendarEvent event;
        public final long triggerMillis;

        Due(@NonNull CalendarEvent event, long triggerMillis) {
            this.event = event;
            this.triggerMillis = triggerMillis;
        }
    }

    private CalendarReminder() {
    }

    /**
     * Nhóm lần nhắc sớm nhất sau {@code nowMillis} (nhiều sự kiện cùng giờ nhắc thì trả hết).
     * Rỗng nếu không còn lần nào.
     */
    @NonNull
    public static List<Due> nextDue(
            @NonNull List<CalendarEvent> events,
            long nowMillis,
            @NonNull ZoneId zone
    ) {
        List<Due> best = new ArrayList<>();
        long bestTrigger = Long.MAX_VALUE;

        LocalDate today = CalendarRecurrence.dateOf(nowMillis, zone);
        for (CalendarEvent event : events) {
            Integer minutes = event.getReminderMinutes();
            if (minutes == null) {
                continue;
            }
            LocalDate startDate = CalendarRecurrence.dateOf(event.getStartMillis(), zone);
            for (int i = 0; i < LOOKAHEAD_DAYS; i++) {
                LocalDate day = today.plusDays(i);
                if (!CalendarRecurrence.occursOn(event, day, startDate)) {
                    continue;
                }
                CalendarEvent occurrence = CalendarRecurrence.copyOn(event, day, zone);
                long trigger = occurrence.getStartMillis() - minutes * 60_000L;
                if (trigger <= nowMillis) {
                    continue;
                }
                if (trigger < bestTrigger) {
                    bestTrigger = trigger;
                    best.clear();
                }
                if (trigger == bestTrigger) {
                    best.add(new Due(occurrence, trigger));
                }
                break;
            }
        }
        return best;
    }
}
