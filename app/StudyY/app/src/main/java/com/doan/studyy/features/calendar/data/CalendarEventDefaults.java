package com.doan.studyy.features.calendar.data;

import androidx.annotation.NonNull;

import java.time.LocalTime;

/** Giờ mặc định cho lịch mới: giờ kế tiếp, kéo dài một giờ. */
public final class CalendarEventDefaults {

    private CalendarEventDefaults() {
    }

    public static int startMinutes(@NonNull LocalTime now) {
        int minute = now.getHour() * 60 + now.getMinute();
        return Math.min(23 * 60, (minute / 60 + 1) * 60);
    }

    public static int endMinutes(int startMinutes) {
        return Math.min(24 * 60 - 1, startMinutes + 60);
    }
}
