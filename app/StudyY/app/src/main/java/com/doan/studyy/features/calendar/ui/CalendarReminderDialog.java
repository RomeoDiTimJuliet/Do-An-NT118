package com.doan.studyy.features.calendar.ui;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.doan.studyy.R;

/** Chọn nhắc trước bao nhiêu phút cho một sự kiện lịch. */
final class CalendarReminderDialog {

    /** Giá trị phút của từng dòng; dòng đầu (null) là "Không nhắc". */
    private static final Integer[] OPTIONS = {null, 0, 5, 10, 15, 30, 60, 1440};

    interface Listener {
        void onPicked(@Nullable Integer minutes);
    }

    private CalendarReminderDialog() {
    }

    @NonNull
    static String describe(@NonNull Context context, @Nullable Integer minutes) {
        if (minutes == null) {
            return context.getString(R.string.calendar_reminder_none);
        }
        if (minutes == 0) {
            return context.getString(R.string.calendar_reminder_at_start);
        }
        if (minutes == 60) {
            return context.getString(R.string.calendar_reminder_hour);
        }
        if (minutes == 1440) {
            return context.getString(R.string.calendar_reminder_day);
        }
        return context.getString(R.string.calendar_reminder_minutes, minutes);
    }

    static void show(@NonNull Context context, @Nullable Integer current, @NonNull Listener listener) {
        String[] labels = new String[OPTIONS.length];
        int checked = 0;
        for (int i = 0; i < OPTIONS.length; i++) {
            labels[i] = describe(context, OPTIONS[i]);
            if (java.util.Objects.equals(OPTIONS[i], current)) {
                checked = i;
            }
        }
        new AlertDialog.Builder(context)
                .setTitle(R.string.tv_calendar_reminder_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    listener.onPicked(OPTIONS[which]);
                    dialog.dismiss();
                })
                .show();
    }
}
