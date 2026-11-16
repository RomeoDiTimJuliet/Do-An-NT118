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
        };

        // Bo su kien da huy (STATUS 2) va ban ngoai le cua chuoi lap (ORIGINAL_ID khac null).
        String selection = CalendarContract.Events.DELETED + " = 0 AND "
                + CalendarContract.Events.STATUS + " != "
                + CalendarContract.Events.STATUS_CANCELED + " AND "
                + CalendarContract.Events.ORIGINAL_ID + " IS NULL AND ("
                + CalendarContract.Events.RRULE + " IS NOT NULL OR "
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
        return event;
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
        if (rule == null) {
            values.put(CalendarContract.Events.DTEND, event.getEndMillis());
            values.putNull(CalendarContract.Events.RRULE);
            values.putNull(CalendarContract.Events.DURATION);
        } else {
            // Su kien lap phai dung DURATION va khong co DTEND.
            long seconds = Math.max(60L, (event.getEndMillis() - event.getStartMillis()) / 1000L);
            values.put(CalendarContract.Events.RRULE, rule);
            values.put(CalendarContract.Events.DURATION, "P" + seconds + "S");
            values.putNull(CalendarContract.Events.DTEND);
        }
        return values;
    }

    @Nullable
    static String ruleOf(@NonNull CalendarEvent event) {
        switch (event.getRecurrence()) {
            case DAILY:
                return "FREQ=DAILY";
            case WEEKLY:
                return "FREQ=WEEKLY";
            case CUSTOM:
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
                return "FREQ=WEEKLY;BYDAY=" + byDay;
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
