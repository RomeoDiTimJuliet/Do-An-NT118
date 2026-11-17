package com.doan.studyy.features.calendar.ui;

import android.app.TimePickerDialog;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

/**
 * Popup chon gio hien ngay tren man tao / sua su kien, thay cho man hinh rieng.
 */
final class CalendarTimeDialog {

    interface Listener {
        /** @param minutesOfDay so phut ke tu 00:00 (0..1439) */
        void onPicked(int minutesOfDay);
    }

    private CalendarTimeDialog() {
        throw new AssertionError("Khong tao instance cho CalendarTimeDialog");
    }

    static void show(
            @NonNull Context context,
            @StringRes int title,
            int initialMinutes,
            @NonNull Listener listener
    ) {
        int safe = Math.max(0, Math.min(initialMinutes, 24 * 60 - 1));

        TimePickerDialog dialog = new TimePickerDialog(
                context,
                (view, hour, minute) -> listener.onPicked(hour * 60 + minute),
                safe / 60,
                safe % 60,
                true
        );
        dialog.setTitle(title);
        dialog.show();
    }
}
