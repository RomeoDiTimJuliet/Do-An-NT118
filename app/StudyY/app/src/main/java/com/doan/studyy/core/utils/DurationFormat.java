package com.doan.studyy.core.utils;

import androidx.annotation.NonNull;

import java.util.Locale;

/**
 * Dinh dang thoi luong de hien thi len man hinh hoc.
 *
 * <p>Ba kieu duoc dung trong module Study:
 * <ul>
 *   <li>{@link #clock(long)} — "01:23:45" cho dong ho dem dang chay.</li>
 *   <li>{@link #shortDuration(long)} — "1 giờ 05 phút" cho the tom tat.</li>
 *   <li>{@link #summaryDuration(long)} — "00:00:30" cho man hinh ket thuc.</li>
 * </ul>
 */
public final class DurationFormat {

    private DurationFormat() {
        throw new AssertionError("No instance for DurationFormat");
    }

    /**
     * {@code HH:MM:SS} (gio khong gioi han o 24).
     *
     * <p>Am hoac am duoc coi la 0: dong ho khong bao gio hien "-00:01".
     */
    @NonNull
    public static String clock(long totalSeconds) {
        long safe = Math.max(0L, totalSeconds);
        long hours = safe / 3600L;
        long minutes = (safe % 3600L) / 60L;
        long seconds = safe % 60L;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, seconds);
    }

    /**
     * "1 giờ 05 phút" — bo phan gio khi bang 0.
     *
     * <p>Duoi mot phut hien "dưới 1 phút" thay vi "0 phút", vi nguoi dung vua
     * hoc 20 giay ma thay "0 phút" se tuong ung dung bi loi.
     */
    @NonNull
    public static String shortDuration(long totalSeconds) {
        long safe = Math.max(0L, totalSeconds);
        long hours = safe / 3600L;
        long minutes = (safe % 3600L) / 60L;

        if (hours > 0L) {
            return String.format(Locale.ROOT, "%d giờ %02d phút", hours, minutes);
        }
        if (minutes > 0L) {
            return String.format(Locale.ROOT, "%d phút", minutes);
        }
        return "dưới 1 phút";
    }

    /** {@code HH:MM:SS} dung cho man hinh tong ket (cung dinh dang voi dong ho). */
    @NonNull
    public static String summaryDuration(long totalSeconds) {
        return clock(totalSeconds);
    }
}
