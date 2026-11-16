package com.doan.studyy.features.calendar.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class IcsCodecTest {

    private static final long START = Instant.parse("2026-11-16T02:00:00Z").toEpochMilli();
    private static final long HOUR = 3600L * 1000;

    private static IcsCodec.Result parse(String... lines) {
        return IcsCodec.parse(String.join("\r\n", lines) + "\r\n");
    }

    @Test
    public void roundTripKeepsFieldsAndRecurrence() {
        CalendarEvent plain = CalendarEvent.create("Hop nhom, phong A; tang 2", "Dong 1\nDong 2", START, START + HOUR);
        CalendarEvent daily = CalendarEvent.create("Ngay", null, START, START + HOUR);
        daily.setRecurrence(CalendarEvent.Recurrence.DAILY);
        CalendarEvent custom = CalendarEvent.create("Tuy chinh", null, START, START + HOUR);
        custom.setRecurrence(CalendarEvent.Recurrence.CUSTOM);
        custom.setWeekdays(Arrays.asList(2, 4));

        String ics = IcsCodec.export(Arrays.asList(plain, daily, custom));
        IcsCodec.Result result = IcsCodec.parse(ics);

        assertEquals(0, result.skipped);
        assertEquals(3, result.events.size());

        CalendarEvent a = result.events.get(0);
        assertEquals("Hop nhom, phong A; tang 2", a.getTitle());
        assertEquals("Dong 1\nDong 2", a.getNote());
        assertEquals(START, a.getStartMillis());
        assertEquals(START + HOUR, a.getEndMillis());

        assertEquals(CalendarEvent.Recurrence.DAILY, result.events.get(1).getRecurrence());
        assertEquals(CalendarEvent.Recurrence.CUSTOM, result.events.get(2).getRecurrence());
        assertEquals(Arrays.asList(2, 4), result.events.get(2).getWeekdays());
    }

    @Test
    public void longLinesAreFoldedAndUnfolded() {
        StringBuilder title = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            title.append("Tiêu đề dài ");
        }
        CalendarEvent event = CalendarEvent.create(title.toString().trim(), null, START, START + HOUR);

        String ics = IcsCodec.export(Collections.singletonList(event));
        for (String physical : ics.split("\r\n")) {
            assertTrue(physical.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 75);
        }
        assertEquals(title.toString().trim(), IcsCodec.parse(ics).events.get(0).getTitle());
    }

    @Test
    public void parsesUtcAndDurationAndDefaults() {
        IcsCodec.Result result = parse(
                "BEGIN:VCALENDAR",
                "BEGIN:VEVENT",
                "SUMMARY:Co duration",
                "DTSTART:20261116T020000Z",
                "DURATION:PT90M",
                "END:VEVENT",
                "BEGIN:VEVENT",
                "DTSTART:20261116T020000Z",
                "END:VEVENT",
                "END:VCALENDAR");

        assertEquals(2, result.events.size());
        assertEquals(START + 90 * 60 * 1000L, result.events.get(0).getEndMillis());
        assertEquals("(Không tiêu đề)", result.events.get(1).getTitle());
        assertEquals(START + HOUR, result.events.get(1).getEndMillis());
    }

    @Test
    public void parsesTzidAndDateOnly() {
        IcsCodec.Result result = parse(
                "BEGIN:VEVENT",
                "SUMMARY:Gio VN",
                "DTSTART;TZID=Asia/Ho_Chi_Minh:20261116T090000",
                "DTEND;TZID=Asia/Ho_Chi_Minh:20261116T100000",
                "END:VEVENT",
                "BEGIN:VEVENT",
                "SUMMARY:Ca ngay",
                "DTSTART;VALUE=DATE:20261117",
                "DTEND;VALUE=DATE:20261118",
                "END:VEVENT");

        assertEquals(2, result.events.size());
        assertEquals(START, result.events.get(0).getStartMillis());
        CalendarEvent allDay = result.events.get(1);
        assertEquals(24 * HOUR, allDay.getEndMillis() - allDay.getStartMillis());
    }

    @Test
    public void skipsCancelledExceptionsInvalidAndOutOfRange() {
        IcsCodec.Result result = parse(
                "BEGIN:VEVENT",
                "DTSTART:20261116T020000Z",
                "STATUS:CANCELLED",
                "END:VEVENT",
                "BEGIN:VEVENT",
                "DTSTART:20261116T020000Z",
                "RECURRENCE-ID:20261123T020000Z",
                "END:VEVENT",
                "BEGIN:VEVENT",
                "SUMMARY:Khong co gio",
                "END:VEVENT",
                "BEGIN:VEVENT",
                "DTSTART:not-a-date",
                "END:VEVENT",
                "BEGIN:VEVENT",
                "DTSTART:21500101T000000Z",
                "END:VEVENT",
                "BEGIN:VEVENT",
                "SUMMARY:Hop le",
                "DTSTART:20261116T020000Z",
                "END:VEVENT");

        assertEquals(1, result.events.size());
        assertEquals(5, result.skipped);
        assertEquals("Hop le", result.events.get(0).getTitle());
    }

    @Test
    public void emptyOrGarbageInputGivesNoEvents() {
        assertTrue(IcsCodec.parse(null).events.isEmpty());
        assertTrue(IcsCodec.parse("").events.isEmpty());
        assertTrue(IcsCodec.parse("hello\r\nworld").events.isEmpty());
    }

    @Test
    public void importIsCappedAtMaxEvents() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < IcsCodec.MAX_EVENTS + 10; i++) {
            sb.append("BEGIN:VEVENT\r\nDTSTART:20261116T020000Z\r\nEND:VEVENT\r\n");
        }
        IcsCodec.Result result = IcsCodec.parse(sb.toString());

        assertEquals(IcsCodec.MAX_EVENTS, result.events.size());
        assertEquals(10, result.skipped);
    }

    @Test
    public void escapeRoundTrips() {
        String text = "a\\b;c,d\ne";
        assertEquals(text, IcsCodec.unescape(IcsCodec.escape(text)));
    }
}
