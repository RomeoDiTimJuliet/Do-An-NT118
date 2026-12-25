package com.doan.studyy.core.utils;

import androidx.annotation.NonNull;

import java.util.Locale;

/**
 * Định dạng thời lượng để hiển thị lên màn hình học.
 *
 * <p>Ba kiểu được dùng trong module Study:
 * <ul>
 *   <li>{@link #clock(long)} — "01:23:45" cho đồng hồ đếm đang chạy.</li>
 *   <li>{@link #shortDuration(long)} — "1 giờ 05 phút" cho thẻ tóm tắt.</li>
 *   <li>{@link #summaryDuration(long)} — "00:00:30" cho màn hình kết thúc.</li>
 * </ul>
 */
public final class DurationFormat {

    private DurationFormat() {
        throw new AssertionError("No instance for DurationFormat");
    }

    /**
     * {@code HH:MM:SS} (giờ không giới hạn ở 24).
     *
     * <p>Âm hoặc âm được coi là 0: đồng hồ không bao giờ hiện "-00:01".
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
     * "1 giờ 05 phút" — bỏ phần giờ khi bằng 0.
     *
     * <p>Dưới một phút hiện "dưới 1 phút" thay vì "0 phút", vì người dùng vừa
     * học 20 giây mà thấy "0 phút" sẽ tưởng ứng dụng bị lỗi.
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

    /** {@code HH:MM:SS} dùng cho màn hình tổng kết (cùng định dạng với đồng hồ). */
    @NonNull
    public static String summaryDuration(long totalSeconds) {
        return clock(totalSeconds);
    }
}
