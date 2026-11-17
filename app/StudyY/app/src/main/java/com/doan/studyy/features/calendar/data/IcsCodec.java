package com.doan.studyy.features.calendar.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Doc/ghi tep iCalendar ({@code .ics}, RFC 5545) cho nut Xuat lich / Nhap lich.
 *
 * <p>Chi ho tro phan app dung duoc: VEVENT voi SUMMARY, DESCRIPTION,
 * DTSTART, DTEND/DURATION va RRULE (DAILY, WEEKLY, BYDAY). Su kien bi huy,
 * ban ngoai le cua chuoi lap va su kien ngoai nam 1970-2100 bi bo qua.
 */
public final class IcsCodec {

    /** Ket qua nhap: cac su kien doc duoc va so su kien bi bo qua. */
    public static final class Result {
        @NonNull
        public final List<CalendarEvent> events;
        public final int skipped;

        Result(@NonNull List<CalendarEvent> events, int skipped) {
            this.events = events;
            this.skipped = skipped;
        }
    }

    public static final int MAX_EVENTS = 500;

    private static final long MIN_MILLIS = 0L;
    private static final long MAX_MILLIS = 4102444800000L; // 2100-01-01T00:00:00Z
    private static final String[] DAY_CODES = {"MO", "TU", "WE", "TH", "FR", "SA", "SU"};
    private static final String CRLF = "\r\n";
    private static final DateTimeFormatter UTC_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.ROOT).withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter LOCAL_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss", Locale.ROOT);

    private IcsCodec() {
        throw new AssertionError("Khong tao instance cho IcsCodec");
    }

    // ------------------------------------------------------------------ ghi

    @NonNull
    public static String export(@NonNull List<CalendarEvent> events) {
        StringBuilder out = new StringBuilder();
        line(out, "BEGIN:VCALENDAR");
        line(out, "VERSION:2.0");
        line(out, "PRODID:-//StudyY//Calendar//VI");
        line(out, "CALSCALE:GREGORIAN");

        String stamp = UTC_STAMP.format(Instant.now());
        for (CalendarEvent event : events) {
            line(out, "BEGIN:VEVENT");
            line(out, "UID:" + event.getId() + "@studyy");
            line(out, "DTSTAMP:" + stamp);
            line(out, "DTSTART:" + UTC_STAMP.format(Instant.ofEpochMilli(event.getStartMillis())));
            line(out, "DTEND:" + UTC_STAMP.format(Instant.ofEpochMilli(event.getEndMillis())));
            line(out, "SUMMARY:" + escape(event.getTitle()));
            String note = event.getNote();
            if (note != null && !note.isEmpty()) {
                line(out, "DESCRIPTION:" + escape(note));
            }
            String rule = ruleOf(event);
            if (rule != null) {
                line(out, "RRULE:" + rule);
            }
            String rdate = DeviceCalendar.rdateOf(event);
            if (rdate != null) {
                // rdateOf tra "TZID;gia_tri": doi sang cu phap RDATE;TZID=...:gia_tri.
                int semi = rdate.indexOf(';');
                line(out, "RDATE;TZID=" + rdate.substring(0, semi) + ":" + rdate.substring(semi + 1));
            }
            line(out, "END:VEVENT");
        }

        line(out, "END:VCALENDAR");
        return out.toString();
    }

    @Nullable
    private static String ruleOf(@NonNull CalendarEvent event) {
        switch (event.getRecurrence()) {
            case DAILY:
                return "FREQ=DAILY" + DeviceCalendar.untilPart(event);
            case WEEKLY:
                return DeviceCalendar.weeklyRule(event);
            case CUSTOM:
                if (!event.getCustomDates().isEmpty()) {
                    return null;
                }
                StringBuilder days = new StringBuilder();
                for (int day : event.getWeekdays()) {
                    if (days.length() > 0) {
                        days.append(',');
                    }
                    days.append(DAY_CODES[day - 1]);
                }
                return (days.length() == 0 ? "FREQ=WEEKLY" : "FREQ=WEEKLY;BYDAY=" + days)
                        + DeviceCalendar.untilPart(event);
            default:
                return null;
        }
    }

    @NonNull
    static String escape(@NonNull String text) {
        StringBuilder sb = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '\\':
                    sb.append("\\\\");
                    break;
                case ';':
                    sb.append("\\;");
                    break;
                case ',':
                    sb.append("\\,");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    break;
                default:
                    sb.append(ch);
            }
        }
        return sb.toString();
    }

    /** Ghi mot dong, gap o 75 byte UTF-8 (dong tiep bat dau bang dau cach). */
    private static void line(@NonNull StringBuilder out, @NonNull String text) {
        int octets = 0;
        int limit = 75;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            int size = new String(Character.toChars(cp)).getBytes(StandardCharsets.UTF_8).length;
            if (octets + size > limit) {
                out.append(CRLF).append(' ');
                octets = 1;
                limit = 75;
            }
            out.appendCodePoint(cp);
            octets += size;
            i += Character.charCount(cp);
        }
        out.append(CRLF);
    }

    // ------------------------------------------------------------------ doc

    @NonNull
    public static Result parse(@Nullable String text) {
        List<CalendarEvent> events = new ArrayList<>();
        int skipped = 0;

        if (text == null || text.isEmpty()) {
            return new Result(events, 0);
        }

        String summary = null;
        String description = null;
        String dtStart = null;
        String dtStartParams = null;
        String dtEnd = null;
        String dtEndParams = null;
        String duration = null;
        String rrule = null;
        StringBuilder rdates = new StringBuilder();
        boolean cancelled = false;
        boolean exception = false;
        boolean inEvent = false;

        for (String raw : unfold(text)) {
            String upper = raw.toUpperCase(Locale.ROOT);

            if (upper.equals("BEGIN:VEVENT")) {
                inEvent = true;
                summary = description = dtStart = dtStartParams = dtEnd = dtEndParams = null;
                duration = rrule = null;
                rdates.setLength(0);
                cancelled = false;
                exception = false;
                continue;
            }

            if (upper.equals("END:VEVENT")) {
                if (inEvent) {
                    CalendarEvent event = cancelled || exception ? null : build(
                            summary, description, dtStart, dtStartParams,
                            dtEnd, dtEndParams, duration, rrule, rdates.toString());
                    if (event == null) {
                        skipped++;
                    } else if (events.size() < MAX_EVENTS) {
                        events.add(event);
                    } else {
                        skipped++;
                    }
                }
                inEvent = false;
                continue;
            }

            if (!inEvent) {
                continue;
            }

            int colon = colonIndex(raw);
            if (colon <= 0) {
                continue;
            }

            String head = raw.substring(0, colon);
            String value = raw.substring(colon + 1);
            int semi = head.indexOf(';');
            String name = (semi < 0 ? head : head.substring(0, semi)).toUpperCase(Locale.ROOT);
            String params = semi < 0 ? "" : head.substring(semi + 1);

            switch (name) {
                case "SUMMARY":
                    summary = unescape(value);
                    break;
                case "DESCRIPTION":
                    description = unescape(value);
                    break;
                case "DTSTART":
                    dtStart = value.trim();
                    dtStartParams = params;
                    break;
                case "DTEND":
                    dtEnd = value.trim();
                    dtEndParams = params;
                    break;
                case "DURATION":
                    duration = value.trim();
                    break;
                case "RRULE":
                    rrule = value.trim();
                    break;
                case "RDATE":
                    if (rdates.length() > 0) {
                        rdates.append(',');
                    }
                    rdates.append(value.trim());
                    break;
                case "STATUS":
                    cancelled = "CANCELLED".equalsIgnoreCase(value.trim());
                    break;
                case "RECURRENCE-ID":
                    exception = true;
                    break;
                default:
                    break;
            }
        }

        return new Result(events, skipped);
    }

    @Nullable
    private static CalendarEvent build(
            @Nullable String summary,
            @Nullable String description,
            @Nullable String dtStart,
            @Nullable String dtStartParams,
            @Nullable String dtEnd,
            @Nullable String dtEndParams,
            @Nullable String duration,
            @Nullable String rrule,
            @Nullable String rdates
    ) {
        if (dtStart == null) {
            return null;
        }

        boolean allDay = isDate(dtStart, dtStartParams);
        long start = parseTime(dtStart, dtStartParams);
        if (start < 0) {
            return null;
        }

        long end = dtEnd == null ? -1L : parseTime(dtEnd, dtEndParams);
        if (end <= start) {
            end = start + DeviceCalendar.durationMillis(duration, allDay);
        }

        if (start < MIN_MILLIS || end > MAX_MILLIS) {
            return null;
        }

        String title = summary == null || summary.trim().isEmpty()
                ? "(Không tiêu đề)" : summary.trim();
        String note = description == null || description.trim().isEmpty() ? null : description;

        CalendarEvent event = CalendarEvent.create(title, note, start, end);
        DeviceCalendar.applyRule(event, rrule, start);
        DeviceCalendar.applyRdate(event, rdates, start);
        return event;
    }

    private static boolean isDate(@NonNull String value, @Nullable String params) {
        return value.length() == 8
                || (params != null && params.toUpperCase(Locale.ROOT).contains("VALUE=DATE")
                && !params.toUpperCase(Locale.ROOT).contains("VALUE=DATE-TIME"));
    }

    /** Epoch millis, hoac -1 khi khong doc duoc. */
    static long parseTime(@NonNull String value, @Nullable String params) {
        try {
            if (isDate(value, params)) {
                return LocalDate.parse(value.substring(0, 8), DateTimeFormatter.BASIC_ISO_DATE)
                        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
            }

            boolean utc = value.endsWith("Z") || value.endsWith("z");
            String body = utc ? value.substring(0, value.length() - 1) : value;
            LocalDateTime local = LocalDateTime.parse(body, LOCAL_STAMP);

            ZoneId zone = utc ? ZoneOffset.UTC : zoneOf(params);
            return local.atZone(zone).toInstant().toEpochMilli();
        } catch (RuntimeException e) {
            return -1L;
        }
    }

    @NonNull
    private static ZoneId zoneOf(@Nullable String params) {
        if (params != null) {
            for (String part : params.split(";")) {
                if (part.toUpperCase(Locale.ROOT).startsWith("TZID=")) {
                    String id = part.substring(5).replace("\"", "");
                    try {
                        return ZoneId.of(id);
                    } catch (RuntimeException ignored) {
                        break;
                    }
                }
            }
        }
        return ZoneId.systemDefault();
    }

    /** Vi tri dau hai cham dau tien nam ngoai dau nhay kep. */
    private static int colonIndex(@NonNull String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                quoted = !quoted;
            } else if (ch == ':' && !quoted) {
                return i;
            }
        }
        return -1;
    }

    /** Noi cac dong bi gap (dong tiep bat dau bang dau cach hoac tab). */
    @NonNull
    private static List<String> unfold(@NonNull String text) {
        List<String> lines = new ArrayList<>();
        for (String piece : text.split("\r\n|\n|\r")) {
            if (!lines.isEmpty() && !piece.isEmpty()
                    && (piece.charAt(0) == ' ' || piece.charAt(0) == '\t')) {
                int last = lines.size() - 1;
                lines.set(last, lines.get(last) + piece.substring(1));
            } else if (!piece.isEmpty()) {
                lines.add(piece);
            }
        }
        return lines;
    }

    @NonNull
    static String unescape(@NonNull String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                sb.append(next == 'n' || next == 'N' ? '\n' : next);
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }
}
