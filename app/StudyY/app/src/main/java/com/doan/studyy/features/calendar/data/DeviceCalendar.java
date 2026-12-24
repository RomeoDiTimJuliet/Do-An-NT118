package com.doan.studyy.features.calendar.data;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.CalendarContract;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * Đọc/ghi lịch của thiết bị qua {@link CalendarContract}.
 *
 * <p>Chỉ cần quyền {@code READ_CALENDAR}/{@code WRITE_CALENDAR} (xin lúc chạy).
 * Mọi hàm trả về rỗng / false khi chưa có quyền, hoặc khi provider lỗi, để màn
 * lịch vẫn chạy bằng bản lưu nội bộ.
 *
 * <p>Quy tắc lặp được dịch sang {@link CalendarEvent.Recurrence}: DAILY,
 * WEEKLY (không có hoặc chỉ 1 thứ trùng ngày bắt đầu) và CUSTOM (nhiều thứ
 * trong {@code BYDAY}). Các kiểu khác (tháng, năm, INTERVAL &gt; 1) không có
 * trong app nên chỉ hiện lần đầu tiên.
 */
public final class DeviceCalendar {

    /** Số sự kiện tối đa đọc mỗi lần, để không đọc quá nhiều lịch lớn. */
    public static final int MAX_EVENTS = 500;

    public static final long LOOKBACK_MILLIS = 30L * 24 * 3600 * 1000;
    private static final long DEFAULT_DURATION_MILLIS = 3600L * 1000;
    private static final String[] DAY_CODES = {"MO", "TU", "WE", "TH", "FR", "SA", "SU"};

    private DeviceCalendar() {
        throw new AssertionError("Không tạo instance cho DeviceCalendar");
    }

    public static boolean canRead(@NonNull Context context) {
        return granted(context, Manifest.permission.READ_CALENDAR);
    }

    public static boolean canWrite(@NonNull Context context) {
        return canRead(context) && granted(context, Manifest.permission.WRITE_CALENDAR);
    }

    private static boolean granted(@NonNull Context context, @NonNull String permission) {
        return ContextCompat.checkSelfPermission(context, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Sự kiện trên thiết bị (đã bỏ qua cái bị xóa); {@code deviceEventId} được điền sẵn.
     *
     * @return null khi không đọc được (chưa có quyền, provider lỗi), để người gọi
     *         không nhầm "không đọc được" với "lịch trống" rồi xóa dữ liệu đã lưu
     */
    @Nullable
    public static List<CalendarEvent> readEvents(@NonNull Context context) {
        List<CalendarEvent> result = new ArrayList<>();
        if (!canRead(context)) {
            return null;
        }

        String[] projection = {
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DESCRIPTION,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.DURATION,
                CalendarContract.Events.ALL_DAY,
                CalendarContract.Events.RRULE,
                CalendarContract.Events.ACCESS_LEVEL,
                CalendarContract.Events.RDATE,
        };

        // Bỏ sự kiện đã hủy (STATUS 2) và bản ngoại lệ của chuỗi lặp (ORIGINAL_ID khác null).
        String selection = CalendarContract.Events.DELETED + " = 0 AND "
                + "(" + CalendarContract.Events.STATUS + " IS NULL OR "
                + CalendarContract.Events.STATUS + " != "
                + CalendarContract.Events.STATUS_CANCELED + ") AND "
                + CalendarContract.Events.ORIGINAL_ID + " IS NULL AND ("
                + CalendarContract.Events.RRULE + " IS NOT NULL OR "
                + CalendarContract.Events.RDATE + " IS NOT NULL OR "
                + CalendarContract.Events.DTSTART + " >= ?)";
        String[] args = {String.valueOf(System.currentTimeMillis() - LOOKBACK_MILLIS)};

        try (Cursor cursor = context.getContentResolver().query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                args,
                CalendarContract.Events.DTSTART + " ASC")) {

            if (cursor == null) {
                return null;
            }

            while (cursor.moveToNext() && result.size() < MAX_EVENTS) {
                CalendarEvent event = toEvent(cursor);
                if (event != null) {
                    result.add(event);
                }
            }
        } catch (RuntimeException e) {
            // SecurityException (quyền bị thu hồi giữa chừng) hoặc provider lỗi.
            return null;
        }

        return result;
    }

    @Nullable
    private static CalendarEvent toEvent(@NonNull Cursor c) {
        long start = c.getLong(3);
        if (start <= 0L) {
            return null;
        }

        boolean allDay = c.getInt(6) == 1;
        long end = c.isNull(4) ? 0L : c.getLong(4);
        if (end <= start) {
            end = start + durationMillis(c.getString(5), allDay);
        }

        if (allDay) {
            // Sự kiện cả ngày lưu theo UTC; đổi về 0h theo giờ máy để không lệch ngày.
            ZoneId zone = ZoneId.systemDefault();
            // Không dùng LocalDate.ofInstant (API 34): minSdk là 24.
            start = Instant.ofEpochMilli(start).atZone(ZoneOffset.UTC).toLocalDate()
                    .atStartOfDay(zone).toInstant().toEpochMilli();
            end = Instant.ofEpochMilli(end).atZone(ZoneOffset.UTC).toLocalDate()
                    .atStartOfDay(zone).toInstant().toEpochMilli();
            if (end <= start) {
                end = start + 24L * 3600 * 1000;
            }
        }

        String title = c.getString(1);
        CalendarEvent event = CalendarEvent.create(
                title == null || title.trim().isEmpty() ? "(Không tiêu đề)" : title.trim(),
                emptyToNull(c.getString(2)),
                start,
                end
        );
        event.setDeviceEventId(String.valueOf(c.getLong(0)));
        int access = c.isNull(8) ? CalendarContract.Events.ACCESS_DEFAULT : c.getInt(8);
        event.setLocalOnly(access == CalendarContract.Events.ACCESS_PRIVATE
                || access == CalendarContract.Events.ACCESS_CONFIDENTIAL);
        event.setFromDevice(true);
        applyRule(event, c.getString(7), start);
        applyRdate(event, c.getString(9), start);
        return event;
    }

    /**
     * Đọc RDATE ({@code "TZID;20261120T090000,20261122T090000"}) thành danh sách
     * ngày cụ thể. Chỉ lấy phần ngày; ngày bắt đầu cũng là một ngày của chuỗi.
     */
    static void applyRdate(@NonNull CalendarEvent event, @Nullable String rdate, long startMillis) {
        if (rdate == null || rdate.trim().isEmpty() || event.getRecurrence() != CalendarEvent.Recurrence.NONE) {
            return;
        }

        String body = rdate.contains(";") ? rdate.substring(rdate.lastIndexOf(';') + 1) : rdate;
        List<LocalDate> dates = new ArrayList<>();
        dates.add(CalendarRecurrence.dateOf(startMillis));

        for (String part : body.split(",")) {
            String text = part.trim();
            if (text.length() < 8) {
                continue;
            }
            try {
                dates.add(LocalDate.parse(text.substring(0, 8),
                        java.time.format.DateTimeFormatter.BASIC_ISO_DATE));
            } catch (RuntimeException ignored) {
                // Giá trị không đọc được: bỏ qua.
            }
        }

        if (dates.size() > 1) {
            event.setRecurrence(CalendarEvent.Recurrence.CUSTOM);
            event.setCustomDates(dates);
        }
    }

    /** {@code P3600S} / {@code PT1H} / {@code P1D}; sai định dạng thì dùng 1 giờ. */
    static long durationMillis(@Nullable String raw, boolean allDay) {
        long fallback = allDay ? 24L * 3600 * 1000 : DEFAULT_DURATION_MILLIS;
        if (raw == null || raw.length() < 3 || raw.charAt(0) != 'P') {
            return fallback;
        }

        long seconds = 0L;
        long number = 0L;
        boolean hasNumber = false;
        boolean inTime = false;

        for (int i = 1; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (ch == 'T') {
                inTime = true;
            } else if (ch >= '0' && ch <= '9') {
                number = number * 10 + (ch - '0');
                hasNumber = true;
            } else if (hasNumber) {
                switch (ch) {
                    case 'W':
                        seconds += number * 7 * 86400;
                        break;
                    case 'D':
                        seconds += number * 86400;
                        break;
                    case 'H':
                        seconds += number * 3600;
                        break;
                    case 'M':
                        seconds += inTime ? number * 60 : 0;
                        break;
                    case 'S':
                        seconds += number;
                        break;
                    default:
                        return fallback;
                }
                number = 0L;
                hasNumber = false;
            } else {
                return fallback;
            }
        }

        return seconds > 0 ? seconds * 1000 : fallback;
    }

    /** Dịch RRULE sang kiểu lặp của app; không dịch được thì giữ {@code NONE}. */
    static void applyRule(@NonNull CalendarEvent event, @Nullable String rrule, long startMillis) {
        if (rrule == null || rrule.isEmpty()) {
            return;
        }

        String freq = null;
        String byDay = null;
        String untilText = null;
        int count = 0;
        boolean intervalOne = true;

        for (String part : rrule.split(";")) {
            String[] kv = part.split("=", 2);
            if (kv.length != 2) {
                continue;
            }
            switch (kv[0]) {
                case "FREQ":
                    freq = kv[1];
                    break;
                case "UNTIL":
                    untilText = kv[1];
                    break;
                case "COUNT":
                    try {
                        count = Integer.parseInt(kv[1].trim());
                    } catch (NumberFormatException ignored) {
                        count = 0;
                    }
                    break;
                case "BYDAY":
                    byDay = kv[1];
                    break;
                case "INTERVAL":
                    intervalOne = "1".equals(kv[1]);
                    break;
                default:
                    break;
            }
        }

        if (freq == null || !intervalOne) {
            return;
        }

        if ("DAILY".equals(freq)) {
            event.setRecurrence(CalendarEvent.Recurrence.DAILY);
            event.setRepeatUntil(lastDate(untilText, count, startMillis, null));
            return;
        }

        if (!"WEEKLY".equals(freq)) {
            return;
        }

        List<Integer> days = new ArrayList<>();
        if (byDay != null) {
            for (String code : byDay.split(",")) {
                // Bỏ tiền tố "1MO", "-1FR": chỉ lấy hai ký tự cuối.
                String two = code.length() >= 2 ? code.substring(code.length() - 2) : code;
                for (int i = 0; i < DAY_CODES.length; i++) {
                    if (DAY_CODES[i].equals(two) && !days.contains(i + 1)) {
                        days.add(i + 1);
                    }
                }
            }
        }

        int startWeekday = CalendarRecurrence.weekdayValueOf(startMillis);
        if (days.isEmpty() || (days.size() == 1 && days.get(0) == startWeekday)) {
            event.setRecurrence(CalendarEvent.Recurrence.WEEKLY);
        } else {
            event.setRecurrence(CalendarEvent.Recurrence.CUSTOM);
            event.setWeekdays(days);
        }
        // WEEKLY cùng thứ: đếm theo đúng thứ của ngày bắt đầu (không phải mỗi ngày).
        List<Integer> countDays = event.getRecurrence() == CalendarEvent.Recurrence.CUSTOM
                ? days
                : java.util.Collections.singletonList(startWeekday);
        event.setRepeatUntil(lastDate(untilText, count, startMillis, countDays));
    }

    /**
     * Ngày cuối cùng của chuỗi lặp từ UNTIL hoặc COUNT; null nếu không giới hạn.
     *
     * @param weekdays thứ lặp (1..7) cho kiểu theo thứ; null = DAILY / WEEKLY cùng thứ
     */
    @Nullable
    static LocalDate lastDate(
            @Nullable String until,
            int count,
            long startMillis,
            @Nullable List<Integer> weekdays
    ) {
        LocalDate start = CalendarRecurrence.dateOf(startMillis);

        if (until != null && until.length() >= 8) {
            try {
                String text = until.trim();
                if (text.length() >= 15 && (text.endsWith("Z") || text.endsWith("z"))) {
                    java.time.LocalDateTime utc = java.time.LocalDateTime.parse(
                            text.substring(0, 15),
                            java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"));
                    java.time.ZonedDateTime limit = utc.atZone(ZoneOffset.UTC)
                            .withZoneSameInstant(ZoneId.systemDefault());
                    java.time.LocalTime startTime = Instant.ofEpochMilli(startMillis)
                            .atZone(ZoneId.systemDefault()).toLocalTime();
                    // Lần diễn ra cuối là lần có giờ bắt đầu không vượt UNTIL.
                    return limit.toLocalTime().isBefore(startTime)
                            ? limit.toLocalDate().minusDays(1)
                            : limit.toLocalDate();
                }
                return LocalDate.parse(text.substring(0, 8),
                        java.time.format.DateTimeFormatter.BASIC_ISO_DATE);
            } catch (RuntimeException ignored) {
                // UNTIL không đọc được: coi như không giới hạn.
            }
        }

        if (count > 0) {
            if (weekdays == null) {
                // weekdays null = DAILY: mỗi ngày một lần.
                return start.plusDays(count - 1L);
            }
            int found = 0;
            LocalDate day = start;
            // Giới hạn cứng để không lặp vô hạn khi dữ liệu lạ.
            for (int i = 0; i < 366 * 20; i++) {
                if (weekdays.contains(day.getDayOfWeek().getValue())) {
                    found++;
                    if (found >= count) {
                        return day;
                    }
                }
                day = day.plusDays(1);
            }
        }
        return null;
    }

    /** {@code ;UNTIL=...} (UTC, hết ngày cuối theo giờ máy) hoặc chuỗi rỗng. */
    @NonNull
    static String untilPart(@NonNull CalendarEvent event) {
        LocalDate until = event.getRepeatUntil();
        if (until == null) {
            return "";
        }
        Instant end = until.plusDays(1).atStartOfDay(ZoneId.systemDefault())
                .toInstant().minusSeconds(1);
        return ";UNTIL=" + java.time.format.DateTimeFormatter
                .ofPattern("yyyyMMdd'T'HHmmss'Z'", java.util.Locale.ROOT)
                .withZone(ZoneOffset.UTC).format(end);
    }

    @Nullable
    private static String emptyToNull(@Nullable String text) {
        return text == null || text.trim().isEmpty() ? null : text;
    }

    // ------------------------------------------------------------------ ghi

    /**
     * Thêm sự kiện vào lịch có thể ghi của thiết bị.
     *
     * @return id sự kiện trên thiết bị, null nếu không ghi được
     */
    @Nullable
    public static String insert(@NonNull Context context, @NonNull CalendarEvent event) {
        if (!canWrite(context)) {
            return null;
        }

        try {
            long calendarId = writableCalendarId(context.getContentResolver());
            if (calendarId < 0L) {
                return null;
            }

            ContentValues values = values(event);
            values.put(CalendarContract.Events.CALENDAR_ID, calendarId);

            android.net.Uri uri = context.getContentResolver()
                    .insert(CalendarContract.Events.CONTENT_URI, values);
            return uri == null ? null : String.valueOf(ContentUris.parseId(uri));
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static boolean update(@NonNull Context context, @NonNull CalendarEvent event) {
        Long id = parseId(event.getDeviceEventId());
        if (id == null || !canWrite(context)) {
            return false;
        }

        try {
            return context.getContentResolver().update(
                    ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id),
                    values(event),
                    null,
                    null) > 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean delete(@NonNull Context context, @Nullable String deviceEventId) {
        Long id = parseId(deviceEventId);
        if (id == null || !canWrite(context)) {
            return false;
        }

        try {
            return context.getContentResolver().delete(
                    ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id),
                    null,
                    null) > 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @NonNull
    private static ContentValues values(@NonNull CalendarEvent event) {
        ContentValues values = new ContentValues();
        values.put(CalendarContract.Events.TITLE, event.getTitle());
        values.put(CalendarContract.Events.DESCRIPTION, event.getNote());
        values.put(CalendarContract.Events.DTSTART, event.getStartMillis());
        values.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());
        values.put(CalendarContract.Events.ALL_DAY, 0);

        String rule = ruleOf(event);
        String rdate = rdateOf(event);
        if (rule == null && rdate == null) {
            values.put(CalendarContract.Events.DTEND, event.getEndMillis());
            values.putNull(CalendarContract.Events.RRULE);
            values.putNull(CalendarContract.Events.RDATE);
            values.putNull(CalendarContract.Events.DURATION);
        } else {
            // Sự kiện lặp phải dùng DURATION và không có DTEND.
            long seconds = Math.max(60L, (event.getEndMillis() - event.getStartMillis()) / 1000L);
            if (rule == null) {
                values.putNull(CalendarContract.Events.RRULE);
            } else {
                values.put(CalendarContract.Events.RRULE, rule);
            }
            if (rdate == null) {
                values.putNull(CalendarContract.Events.RDATE);
            } else {
                values.put(CalendarContract.Events.RDATE, rdate);
            }
            values.put(CalendarContract.Events.DURATION, "P" + seconds + "S");
            values.putNull(CalendarContract.Events.DTEND);
        }
        return values;
    }

    /**
     * RDATE cho kiểu {@code CUSTOM} có ngày cụ thể: các ngày còn lại ngoài ngày
     * bắt đầu (chính DTSTART đã là một lần diễn ra). Null khi không áp dụng.
     */
    @Nullable
    static String rdateOf(@NonNull CalendarEvent event) {
        if (event.getRecurrence() != CalendarEvent.Recurrence.CUSTOM) {
            return null;
        }
        List<LocalDate> dates = event.getCustomDates();
        if (dates.isEmpty()) {
            return null;
        }

        LocalDate startDate = CalendarRecurrence.dateOf(event.getStartMillis());
        java.time.LocalTime time = Instant.ofEpochMilli(event.getStartMillis())
                .atZone(ZoneId.systemDefault()).toLocalTime();
        java.time.format.DateTimeFormatter stamp =
                java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss", java.util.Locale.ROOT);

        StringBuilder out = new StringBuilder();
        for (LocalDate date : dates) {
            if (date.equals(startDate)) {
                continue;
            }
            if (out.length() > 0) {
                out.append(',');
            }
            out.append(stamp.format(date.atTime(time)));
        }
        return out.length() == 0 ? null : TimeZone.getDefault().getID() + ";" + out;
    }

    /** {@code FREQ=WEEKLY} kèm {@code BYDAY} khi sự kiện chọn thứ cụ thể. */
    @NonNull
    static String weeklyRule(@NonNull CalendarEvent event) {
        StringBuilder byDay = new StringBuilder();
        for (int day : event.getWeekdays()) {
            if (byDay.length() > 0) {
                byDay.append(',');
            }
            byDay.append(DAY_CODES[day - 1]);
        }
        return (byDay.length() == 0 ? "FREQ=WEEKLY" : "FREQ=WEEKLY;BYDAY=" + byDay)
                + untilPart(event);
    }

    @Nullable
    static String ruleOf(@NonNull CalendarEvent event) {
        switch (event.getRecurrence()) {
            case DAILY:
                return "FREQ=DAILY" + untilPart(event);
            case WEEKLY:
                return weeklyRule(event);
            case CUSTOM:
                if (!event.getCustomDates().isEmpty()) {
                    return null;
                }
                List<Integer> days = event.getWeekdays();
                if (days.isEmpty()) {
                    return null;
                }
                StringBuilder byDay = new StringBuilder();
                for (int day : days) {
                    if (byDay.length() > 0) {
                        byDay.append(',');
                    }
                    byDay.append(DAY_CODES[day - 1]);
                }
                return "FREQ=WEEKLY;BYDAY=" + byDay + untilPart(event);
            default:
                return null;
        }
    }

    @Nullable
    private static Long parseId(@Nullable String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Lịch ghi được: ưu tiên lịch chính, nếu không có thì lịch ghi được đầu tiên. */
    private static long writableCalendarId(@NonNull ContentResolver resolver) {
        String[] projection = {
                CalendarContract.Calendars._ID,
                CalendarContract.Calendars.IS_PRIMARY,
        };
        String selection = CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL + " >= ?";
        String[] args = {String.valueOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR)};

        long first = -1L;
        try (Cursor cursor = resolver.query(
                CalendarContract.Calendars.CONTENT_URI, projection, selection, args, null)) {
            if (cursor == null) {
                return -1L;
            }
            while (cursor.moveToNext()) {
                long id = cursor.getLong(0);
                if (cursor.getInt(1) == 1) {
                    return id;
                }
                if (first < 0L) {
                    first = id;
                }
            }
        }
        return first;
    }
}
