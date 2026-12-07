package com.doan.studyy.features.statistics.viewmodel;

import androidx.annotation.NonNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

/**
 * Phép tính ngày / tuần cho hai màn "Phân bổ" (theo ngày) và "Trung bình" (theo tuần).
 * Hàm thuần, truyền {@code today} vào để test được. Tuần bắt đầu từ thứ Hai.
 */
public final class StatisticsPeriod {

    private StatisticsPeriod() {
        throw new AssertionError("No instance for StatisticsPeriod");
    }

    /** Thứ Hai của tuần chứa {@code day}. */
    @NonNull
    public static LocalDate weekStart(@NonNull LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** Không cho đi quá hôm nay vì chưa có dữ liệu. */
    @NonNull
    public static LocalDate clampDay(@NonNull LocalDate day, @NonNull LocalDate today) {
        return day.isAfter(today) ? today : day;
    }

    /** Lùi / tiến {@code delta} ngày, kẹp ở hôm nay. */
    @NonNull
    public static LocalDate shiftDay(@NonNull LocalDate day, int delta, @NonNull LocalDate today) {
        return clampDay(day.plusDays(delta), today);
    }

    /**
     * Lùi / tiến {@code delta} tuần, trả về thứ Hai của tuần đích. Tiến quá tuần hiện tại thì giữ
     * ở tuần hiện tại.
     */
    @NonNull
    public static LocalDate shiftWeek(@NonNull LocalDate weekStart, int delta, @NonNull LocalDate today) {
        LocalDate target = weekStart(weekStart).plusWeeks(delta);
        LocalDate current = weekStart(today);
        return target.isAfter(current) ? current : target;
    }

    public static boolean isCurrentWeek(@NonNull LocalDate day, @NonNull LocalDate today) {
        return weekStart(day).equals(weekStart(today));
    }

    /** "07/12/2026". */
    @NonNull
    public static String dateText(@NonNull LocalDate day) {
        return String.format(Locale.ROOT, "%02d/%02d/%d",
                day.getDayOfMonth(), day.getMonthValue(), day.getYear());
    }

    /** "HÔM NAY · 07/12/2026" hoặc "06/12/2026". */
    @NonNull
    public static String dayLabel(@NonNull LocalDate day, @NonNull LocalDate today) {
        return day.equals(today) ? "HÔM NAY · " + dateText(day) : dateText(day);
    }

    /** "TUẦN NÀY" hoặc "30/11 – 06/12/2026" (thêm năm cho ngày đầu khi tuần vắt qua hai năm). */
    @NonNull
    public static String weekLabel(@NonNull LocalDate weekStart, @NonNull LocalDate today) {
        if (isCurrentWeek(weekStart, today)) {
            return "TUẦN NÀY";
        }
        LocalDate start = weekStart(weekStart);
        LocalDate end = start.plusDays(6);
        String first = start.getYear() == end.getYear()
                ? String.format(Locale.ROOT, "%02d/%02d", start.getDayOfMonth(), start.getMonthValue())
                : dateText(start);
        return first + " – " + dateText(end);
    }

    /** Nhãn trục x của cột thứ {@code index} (0 = T2 ... 6 = CN). */
    @NonNull
    public static String weekdayAxisLabel(int index) {
        int safe = Math.max(0, Math.min(6, index));
        return StatisticsFormat.weekdayLabel(DayOfWeek.of(safe + 1));
    }

    /** Trung bình mỗi ngày của tuần: chia cho số ngày đã trôi qua, 0 khi tuần chưa bắt đầu. */
    public static long dailyAverage(long weekTotalSeconds, int elapsedDays) {
        return elapsedDays <= 0 ? 0L : Math.round((double) weekTotalSeconds / elapsedDays);
    }
}
