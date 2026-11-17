package com.doan.studyy.features.calendar.ui;

/**
 * Ten key dung khi truyen du lieu giua cac man hinh trong module 6.
 *
 * <p>Gom mot cho de khong go sai chuoi o Fragment gui va Fragment nhan. Cac key
 * "result" duoc dat vao {@code savedStateHandle} cua
 * {@code previousBackStackEntry} — man hinh dich khong can biet nguoi goi la ai,
 * va ket qua khong bi mat khi man hinh bi tao lai.
 */
final class CalendarNavArgs {

    // ------------------------------------------------------------ arguments

    /** Id su kien can dieu chinh (String). */
    static final String ARG_EVENT_ID = "eventId";

    /** Ngay nguoi dung dang chon o man lich, epoch day (long); -1 = hom nay. */
    static final String ARG_DAY_EPOCH = "dayEpochDay";

    /** Truong thoi gian dang duoc chon: {@link #TIME_TARGET_START} / {@link #TIME_TARGET_END}. */
    static final String ARG_TIME_TARGET = "timeTarget";

    /** Gia tri ban dau cua bang chon gio (int). */
    static final String ARG_HOUR = "hour";
    static final String ARG_MINUTE = "minute";
    static final String ARG_SECOND = "second";

    /** Kieu lap hien tai: ten enum {@link #RECURRENCE_NONE}... (String). */
    static final String ARG_RECURRENCE = "recurrenceMode";

    /** Cac thu dang chon cho kieu tuy chon (int[], 1..7). */
    static final String ARG_WEEKDAYS = "weekdays";

    /** Cac ngay cu the da chon cho kieu tuy chon (long[], epoch day). */
    static final String ARG_CUSTOM_DATES = "customDates";

    /** Ngay bat dau cua chuoi lap (hang ngay / hang tuan), epoch day (long). */
    static final String ARG_START_EPOCH = "startEpochDay";

    /** Ngay ket thuc cua chuoi lap, epoch day (long); {@link #NO_DATE} = khong ket thuc. */
    static final String ARG_END_EPOCH = "endEpochDay";

    /** Gia tri "chua co ngay" cho cac key epoch day. */
    static final long NO_DATE = Long.MIN_VALUE;

    static final String TIME_TARGET_START = "start";
    static final String TIME_TARGET_END = "end";

    // --------------------------------------------------------------- results

    /** Gio/phut/giay nguoi dung vua chon o man chon gio (int). */
    static final String RESULT_HOUR = "pickedHour";
    static final String RESULT_MINUTE = "pickedMinute";
    static final String RESULT_SECOND = "pickedSecond";

    /** Truong thoi gian ma ket qua gio ap dung vao (String). */
    static final String RESULT_TIME_TARGET = "pickedTimeTarget";

    /** Kieu lap nguoi dung vua chon o man lap lai (String). */
    static final String RESULT_RECURRENCE = "pickedRecurrence";

    /** Cac thu nguoi dung vua chon (int[]). */
    static final String RESULT_WEEKDAYS = "pickedWeekdays";

    /** Cac ngay cu the nguoi dung vua chon (long[], epoch day). */
    static final String RESULT_CUSTOM_DATES = "pickedCustomDates";

    /** Ngay bat dau / ket thuc chuoi lap nguoi dung vua chon (long, {@link #NO_DATE} = khong co). */
    static final String RESULT_REPEAT_START = "pickedRepeatStart";
    static final String RESULT_REPEAT_END = "pickedRepeatEnd";

    /** Dat true o man tao/sua de man lich biet can doc lai du lieu (Boolean). */
    static final String RESULT_RELOAD = "calendarReload";

    private CalendarNavArgs() {
        throw new AssertionError("Khong tao instance cho CalendarNavArgs");
    }
}