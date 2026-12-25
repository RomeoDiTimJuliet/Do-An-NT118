package com.doan.studyy.features.calendar.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Logic thuần cho sự kiện lặp, không phụ thuộc Android / {@code SharedPreferences}.
 *
 * <p>Tách ra khỏi {@link CalendarRepository} để unit test JVM chạy được: phần
 * còn lại của repository chỉ đọc/ghi JSON, còn "sự kiện này có rơi vào ngày kia
 * không" là hàm thuần tính ở đây.
 *
 * <p>Quy ước thứ: 1 = thứ 2 ... 7 = chủ nhật, khớp với
 * {@link DayOfWeek#getValue()} của {@code java.time} (khác {@code Calendar} cũ
 * có chủ nhật = 1).
 */
public final class CalendarRecurrence {

    private CalendarRecurrence() {
        throw new AssertionError("Khong tao instance cho CalendarRecurrence");
    }

    /**
     * Ngày (theo múi giờ hệ thống) của một mốc epoch milliseconds.
     */
    @NonNull
    public static LocalDate dateOf(long millis) {
        return Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    /**
     * Ngày của {@code millis} theo một múi giờ cụ thể (dùng trong test).
     */
    @NonNull
    public static LocalDate dateOf(long millis, @NonNull ZoneId zone) {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate();
    }

    /**
     * Sự kiện có diễn ra trong {@code day} không.
     *
     * <p>Không bao giờ trả {@code true} cho ngày trước ngày bắt đầu: người dùng
     * đặt lịch từ hôm nay thì không được thấy nó ở các ngày đã qua.
     *
     * @param event       sự kiện gốc (chỉ đọc)
     * @param day         ngày đang xét
     * @param startDate   ngày bắt đầu của sự kiện (theo cùng múi giờ với {@code day})
     */
    public static boolean occursOn(
            @NonNull CalendarEvent event,
            @NonNull LocalDate day,
            @NonNull LocalDate startDate
    ) {

        // Chuỗi lặp đã kết thúc: từ ngày sau ngày cuối trở đi không còn xuất hiện.
        LocalDate until = event.getRepeatUntil();
        if (until != null && event.isRecurring() && day.isAfter(until)) {
            return false;
        }

        if (event.getRecurrence() == CalendarEvent.Recurrence.CUSTOM) {
            java.util.List<LocalDate> dates = event.getCustomDates();
            if (!dates.isEmpty()) {
                // Ngày cụ thể do người dùng chọn: chỉ dùng các ngày đó.
                return dates.contains(day);
            }
        }

        if (day.isBefore(startDate)) {
            return false;
        }

        switch (event.getRecurrence()) {
            case DAILY:
                return true;

            case WEEKLY: {
                java.util.List<Integer> weekdays = event.getWeekdays();
                if (weekdays.isEmpty()) {
                    // Sự kiện cũ / lịch máy không có danh sách thứ: cùng thứ
                    // trong tuần với ngày bắt đầu.
                    return day.getDayOfWeek() == startDate.getDayOfWeek();
                }
                return weekdays.contains(day.getDayOfWeek().getValue());
            }

            case CUSTOM: {
                java.util.List<Integer> weekdays = event.getWeekdays();
                if (weekdays.isEmpty()) {
                    // Người dùng chọn "tùy chọn" nhưng không tick thứ nào: coi
                    // như sự kiện chỉ diễn ra đúng ngày bắt đầu, thay vì biến
                    // mất khỏi lịch mà không có thông báo.
                    return day.isEqual(startDate);
                }
                return weekdays.contains(day.getDayOfWeek().getValue());
            }

            case NONE:
            default:
                return day.isEqual(startDate);
        }
    }

    /**
     * Bản sao của {@code event} đã đổi sang {@code day} nhưng giữ nguyên giờ
     * trong ngày và độ dài.
     *
     * <p>Nhờ vậy một sự kiện lặp "9:00-10:00" hiển thị đúng 9:00-10:00 ở mỗi
     * ngày nó xảy ra, và bấm vào bản sao vẫn mở đúng sự kiện gốc (cùng id).
     */
    @NonNull
    public static CalendarEvent copyOn(
            @NonNull CalendarEvent event,
            @NonNull LocalDate day,
            @NonNull ZoneId zone
    ) {

        CalendarEvent copy = event.duplicate();

        java.time.LocalTime startTime = Instant.ofEpochMilli(event.getStartMillis())
                .atZone(zone)
                .toLocalTime();
        java.time.LocalTime endTime = Instant.ofEpochMilli(event.getEndMillis())
                .atZone(zone)
                .toLocalTime();

        long startOfDay = day.atStartOfDay(zone).toInstant().toEpochMilli();
        long startOfNextDay = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        long dayLength = startOfNextDay - startOfDay;

        // Cộng giờ vào nửa đêm của ngày đích; nếu giờ kết thúc nhỏ hơn giờ bắt
        // đầu thì sự kiện vắt qua nửa đêm (ví dụ 23:00-01:00), nên cộng thêm
        // một ngày cho mốc kết thúc.
        long start = startOfDay + startTime.toNanoOfDay() / 1_000_000L;
        long end = startOfDay + endTime.toNanoOfDay() / 1_000_000L;
        if (end < start) {
            end += dayLength;
        }

        copy.setStartMillis(start);
        copy.setEndMillis(end);
        return copy;
    }

    /**
     * Ngày đầu tiên từ {@code from} (tính cả {@code from}) rơi vào một trong các
     * thứ đã chọn; {@code from} nếu danh sách thứ rỗng.
     *
     * <p>Ngày bắt đầu lưu của sự kiện lặp theo tuần phải là một lần diễn ra thật
     * (lịch máy coi DTSTART là lần đầu), nên màn hình lưu dùng hàm này.
     */
    @NonNull
    public static LocalDate firstWeeklyDay(
            @NonNull LocalDate from,
            @NonNull java.util.Collection<Integer> weekdays
    ) {
        if (weekdays.isEmpty()) {
            return from;
        }
        for (int i = 0; i < 7; i++) {
            LocalDate candidate = from.plusDays(i);
            if (weekdays.contains(weekdayValue(candidate))) {
                return candidate;
            }
        }
        return from;
    }

    /**
     * Thứ (1..7) của một ngày, đúng quy ước của {@link CalendarEvent#getWeekdays()}.
     */
    public static int weekdayValue(@NonNull LocalDate day) {
        return day.getDayOfWeek().getValue();
    }

    /**
     * Thứ của một mốc thời gian, theo múi giờ hệ thống.
     */
    public static int weekdayValueOf(long millis) {
        return weekdayValue(dateOf(millis));
    }

    /** True khi danh sách thứ có chứa {@code day}. */
    public static boolean weekdaysContain(
            @Nullable java.util.List<Integer> weekdays,
            @NonNull LocalDate day
    ) {
        return weekdays != null && weekdays.contains(weekdayValue(day));
    }
}