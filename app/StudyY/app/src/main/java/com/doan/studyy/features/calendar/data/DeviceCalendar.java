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
 * Doc/ghi lich cua thiet bi qua {@link CalendarContract}.
 *
 * <p>Chi can quyen {@code READ_CALENDAR}/{@code WRITE_CALENDAR} (xin luc chay).
 * Moi ham tra ve rong / false khi chua co quyen, hoac khi provider loi, de man
 * lich van chay bang ban luu noi bo.
 *
 * <p>Quy tac lap duoc dich sang {@link CalendarEvent.Recurrence}: DAILY,
 * WEEKLY (khong co hoac chi 1 thu trung ngay bat dau) va CUSTOM (nhieu thu
 * trong {@code BYDAY}). Cac kieu khac (thang, nam, INTERVAL &gt; 1) khong co
 * trong app nen chi hien lan dau tien.
 */
public final class DeviceCalendar {

    /** So su kien toi da doc moi lan, de khong doc qua nhieu lich lon. */
    public static final int MAX_EVENTS = 500;

    public static final long LOOKBACK_MILLIS = 30L * 24 * 3600 * 1000;
    private static final long DEFAULT_DURATION_MILLIS = 3600L * 1000;
    private static final String[] DAY_CODES = {"MO", "TU", "WE", "TH", "FR", "SA", "SU"};

    private DeviceCalendar() {
        throw new AssertionError("Khong tao instance cho DeviceCalendar");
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
     * Su kien tren thiet bi (da bo qua cai bi xoa); {@code deviceEventId} duoc dien san.
     *
     * @return null khi khong doc duoc (chua co quyen, provider loi), de nguoi goi
     *         khong nham "khong doc duoc" voi "lich trong" roi xoa du lieu da luu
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

        // Bo su kien da huy (STATUS 2) va ban ngoai le cua chuoi lap (ORIGINAL_ID khac null).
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
            // SecurityException (quyen bi thu hoi giua chung) hoac provider loi.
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
            // Su kien ca ngay luu theo UTC; doi ve 0h theo gio may de khong lech ngay.
            ZoneId zone = ZoneId.systemDefault();
            // Khong dung LocalDate.ofInstant (API 34): minSdk la 24.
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
     * Doc RDATE ({@code "TZID;20261120T090000,20261122T090000"}) thanh danh sach
     * ngay cu the. Chi lay phan ngay; ngay bat dau cung la mot ngay cua chuoi.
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
                // Gia tri khong doc duoc: bo qua.
            }
        }

        if (dates.size() > 1) {
            event.setRecurrence(CalendarEvent.Recurrence.CUSTOM);
            event.setCustomDates(dates);
        }
    }

    /** {@code P3600S} / {@code PT1H} / {@code P1D}; sai dinh dang thi dung 1 gio. */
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

    /** Dich RRULE sang kieu lap cua app; khong dich duoc thi giu {@code NONE}. */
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
                // Bo tien to "1MO", "-1FR": chi lay hai ky tu cuoi.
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
        // WEEKLY cung thu: dem theo dung thu cua ngay bat dau (khong phai moi ngay).
        List<Integer> countDays = event.getRecurrence() == CalendarEvent.Recurrence.CUSTOM
                ? days
                : java.util.Collections.singletonList(startWeekday);
        event.setRepeatUntil(lastDate(untilText, count, startMillis, countDays));
    }

    /**
     * Ngay cuoi cung cua chuoi lap tu UNTIL hoac COUNT; null neu khong gioi han.
     *
     * @param weekdays thu lap (1..7) cho kieu theo thu; null = DAILY / WEEKLY cung thu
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
                    // Lan dien ra cuoi la lan co gio bat dau khong vuot UNTIL.
                    return limit.toLocalTime().isBefore(startTime)
                            ? limit.toLocalDate().minusDays(1)
                            : limit.toLocalDate();
                }
                return LocalDate.parse(text.substring(0, 8),
                        java.time.format.DateTimeFormatter.BASIC_ISO_DATE);
            } catch (RuntimeException ignored) {
                // UNTIL khong doc duoc: coi nhu khong gioi han.
            }
        }

        if (count > 0) {
            if (weekdays == null) {
                // weekdays null = DAILY: moi ngay mot lan.
                return start.plusDays(count - 1L);
            }
            int found = 0;
            LocalDate day = start;
            // Gioi han cung de khong lap vo han khi du lieu la.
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

    /** {@code ;UNTIL=...} (UTC, het ngay cuoi theo gio may) hoac chuoi rong. */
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
     * Them su kien vao lich co the ghi cua thiet bi.
     *
     * @return id su kien tren thiet bi, null neu khong ghi duoc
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
            // Su kien lap phai dung DURATION va khong co DTEND.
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
     * RDATE cho kieu {@code CUSTOM} co ngay cu the: cac ngay con lai ngoai ngay
     * bat dau (chinh DTSTART da la mot lan dien ra). Null khi khong ap dung.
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

    /** {@code FREQ=WEEKLY} kem {@code BYDAY} khi su kien chon thu cu the. */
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

    /** Lich ghi duoc: uu tien lich chinh, neu khong co thi lich ghi duoc dau tien. */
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
