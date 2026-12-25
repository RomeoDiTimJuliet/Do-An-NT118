package com.doan.studyy.features.calendar.ui;

/**
 * Tên key dùng khi truyền dữ liệu giữa các màn hình trong module 6.
 *
 * <p>Gom một chỗ để không gõ sai chuỗi ở Fragment gửi và Fragment nhận. Các key
 * "result" được đặt vào {@code savedStateHandle} của
 * {@code previousBackStackEntry} — màn hình đích không cần biết người gọi là ai,
 * và kết quả không bị mất khi màn hình bị tạo lại.
 */
final class CalendarNavArgs {

    // ------------------------------------------------------------ arguments

    /** Id sự kiện cần điều chỉnh (String). */
    static final String ARG_EVENT_ID = "eventId";

    /** Ngày người dùng đang chọn ở màn lịch, epoch day (long); -1 = hôm nay. */
    static final String ARG_DAY_EPOCH = "dayEpochDay";

    /** Trường thời gian đang được chọn: {@link #TIME_TARGET_START} / {@link #TIME_TARGET_END}. */
    static final String ARG_TIME_TARGET = "timeTarget";

    /** Giá trị ban đầu của bảng chọn giờ (int). */
    static final String ARG_HOUR = "hour";
    static final String ARG_MINUTE = "minute";
    static final String ARG_SECOND = "second";

    /** Kiểu lặp hiện tại: tên enum {@link #RECURRENCE_NONE}... (String). */
    static final String ARG_RECURRENCE = "recurrenceMode";

    /** Các thứ đang chọn cho kiểu tùy chọn (int[], 1..7). */
    static final String ARG_WEEKDAYS = "weekdays";

    /** Các ngày cụ thể đã chọn cho kiểu tùy chọn (long[], epoch day). */
    static final String ARG_CUSTOM_DATES = "customDates";

    /** Ngày bắt đầu của chuỗi lặp (hàng ngày / hàng tuần), epoch day (long). */
    static final String ARG_START_EPOCH = "startEpochDay";

    /** Ngày kết thúc của chuỗi lặp, epoch day (long); {@link #NO_DATE} = không kết thúc. */
    static final String ARG_END_EPOCH = "endEpochDay";

    /** Giá trị "chưa có ngày" cho các key epoch day. */
    static final long NO_DATE = Long.MIN_VALUE;

    static final String TIME_TARGET_START = "start";
    static final String TIME_TARGET_END = "end";

    // --------------------------------------------------------------- results

    /** Giờ/phút/giây người dùng vừa chọn ở màn chọn giờ (int). */
    static final String RESULT_HOUR = "pickedHour";
    static final String RESULT_MINUTE = "pickedMinute";
    static final String RESULT_SECOND = "pickedSecond";

    /** Trường thời gian mà kết quả giờ áp dụng vào (String). */
    static final String RESULT_TIME_TARGET = "pickedTimeTarget";

    /** Kiểu lặp người dùng vừa chọn ở màn lặp lại (String). */
    static final String RESULT_RECURRENCE = "pickedRecurrence";

    /** Các thứ người dùng vừa chọn (int[]). */
    static final String RESULT_WEEKDAYS = "pickedWeekdays";

    /** Các ngày cụ thể người dùng vừa chọn (long[], epoch day). */
    static final String RESULT_CUSTOM_DATES = "pickedCustomDates";

    /** Ngày bắt đầu / kết thúc chuỗi lặp người dùng vừa chọn (long, {@link #NO_DATE} = không có). */
    static final String RESULT_REPEAT_START = "pickedRepeatStart";
    static final String RESULT_REPEAT_END = "pickedRepeatEnd";

    /** Đặt true ở màn tạo/sửa để màn lịch biết cần đọc lại dữ liệu (Boolean). */
    static final String RESULT_RELOAD = "calendarReload";

    private CalendarNavArgs() {
        throw new AssertionError("Khong tao instance cho CalendarNavArgs");
    }
}