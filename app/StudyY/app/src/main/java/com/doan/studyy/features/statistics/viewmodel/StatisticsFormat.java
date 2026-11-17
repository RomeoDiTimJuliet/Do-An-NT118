package com.doan.studyy.features.statistics.viewmodel;

import androidx.annotation.NonNull;

import java.time.DayOfWeek;
import java.time.YearMonth;
import java.util.Locale;

/** Định dạng chữ cho các màn thống kê. Hàm thuần để test được. */
public final class StatisticsFormat {

    private StatisticsFormat() {
        throw new AssertionError("No instance for StatisticsFormat");
    }

    /** "THÁNG 11 / 2026". */
    @NonNull
    public static String monthLabel(@NonNull YearMonth month) {
        return String.format(Locale.ROOT, "THÁNG %d / %d",
                month.getMonthValue(), month.getYear());
    }

    /** Nhãn ngắn trên biểu đồ: "" cho 0, "45p" dưới một giờ, "1h05" từ một giờ. */
    @NonNull
    public static String chartLabel(long seconds) {
        if (seconds <= 0L) {
            return "";
        }
        long minutes = Math.round(seconds / 60.0);
        if (minutes < 1L) {
            return "<1p";
        }
        if (minutes < 60L) {
            return minutes + "p";
        }
        long hours = minutes / 60L;
        long rest = minutes % 60L;
        return rest == 0L
                ? hours + "h"
                : String.format(Locale.ROOT, "%dh%02d", hours, rest);
    }

    /** "T2".."T7", "CN". */
    @NonNull
    public static String weekdayLabel(@NonNull DayOfWeek day) {
        if (day == DayOfWeek.SUNDAY) {
            return "CN";
        }
        return "T" + (day.getValue() + 1);
    }
}
