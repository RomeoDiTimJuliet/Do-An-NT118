package com.doan.studyy.features.calendar.ui;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;
import com.doan.studyy.features.calendar.data.CalendarEvent;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Chuỗi mô tả kiểu lặp hiện trên màn tạo / điều chỉnh sự kiện.
 */
final class CalendarRecurrenceText {

    static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT);

    private CalendarRecurrenceText() {
        throw new AssertionError("Không tạo instance cho CalendarRecurrenceText");
    }

    /**
     * @param weekdays    các thứ đã chọn (1..7), dùng cho kiểu hàng tuần
     * @param customCount số ngày cụ thể đã chọn, dùng cho kiểu tùy chọn
     * @param end         ngày kết thúc chuỗi lặp; null = không kết thúc
     */
    @NonNull
    static String describe(
            @NonNull Context context,
            @NonNull CalendarEvent.Recurrence recurrence,
            @NonNull int[] weekdays,
            int customCount,
            @Nullable LocalDate end
    ) {
        String base;
        switch (recurrence) {
            case DAILY:
                base = context.getString(R.string.hint_calendar_recurrence_daily);
                break;
            case WEEKLY:
                base = weekdays.length == 0
                        ? context.getString(R.string.hint_calendar_recurrence_weekly)
                        : context.getString(R.string.hint_calendar_recurrence_weekly_days,
                                weekdayNames(context, weekdays));
                break;
            case CUSTOM:
                return customCount > 0
                        ? context.getString(R.string.hint_calendar_recurrence_custom_dates, customCount)
                        : context.getString(R.string.hint_calendar_recurrence_custom);
            case NONE:
            default:
                return context.getString(R.string.hint_calendar_recurrence_none);
        }

        if (end == null) {
            return base;
        }
        return context.getString(R.string.hint_calendar_recurrence_until,
                base, DATE_FORMAT.format(end));
    }

    /** "T2, T4, CN" theo thứ tự tuần. */
    @NonNull
    static String weekdayNames(@NonNull Context context, @NonNull int[] weekdays) {
        int[] names = {
                R.string.tv_calendar_weekday_mon,
                R.string.tv_calendar_weekday_tue,
                R.string.tv_calendar_weekday_wed,
                R.string.tv_calendar_weekday_thu,
                R.string.tv_calendar_weekday_fri,
                R.string.tv_calendar_weekday_sat,
                R.string.tv_calendar_weekday_sun,
        };

        StringBuilder out = new StringBuilder();
        for (int day = 1; day <= 7; day++) {
            for (int picked : weekdays) {
                if (picked == day) {
                    if (out.length() > 0) {
                        out.append(", ");
                    }
                    out.append(context.getString(names[day - 1]));
                    break;
                }
            }
        }
        return out.toString();
    }
}
