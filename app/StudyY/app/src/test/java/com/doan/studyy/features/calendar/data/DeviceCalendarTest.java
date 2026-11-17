package com.doan.studyy.features.calendar.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;

public class DeviceCalendarTest {

    private static final long HOUR = 3600L * 1000;

    /** Thu hai 2026-11-16 09:00 theo gio may. */
    private static long monday() {
        return LocalDate.of(2026, 11, 16).atTime(9, 0)
                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static CalendarEvent ruled(String rrule) {
        CalendarEvent event = CalendarEvent.create("x", null, monday(), monday() + HOUR);
        DeviceCalendar.applyRule(event, rrule, monday());
        return event;
    }

    @Test
    public void durationParsesCommonForms() {
        assertEquals(3600_000L, DeviceCalendar.durationMillis("P3600S", false));
        assertEquals(3600_000L, DeviceCalendar.durationMillis("PT1H", false));
        assertEquals(5400_000L, DeviceCalendar.durationMillis("PT1H30M", false));
        assertEquals(86_400_000L, DeviceCalendar.durationMillis("P1D", true));
        assertEquals(7 * 86_400_000L, DeviceCalendar.durationMillis("P1W", false));
    }

    @Test
    public void durationFallsBackWhenMissingOrMalformed() {
        assertEquals(HOUR, DeviceCalendar.durationMillis(null, false));
        assertEquals(HOUR, DeviceCalendar.durationMillis("abc", false));
        assertEquals(HOUR, DeviceCalendar.durationMillis("P", false));
        assertEquals(24 * HOUR, DeviceCalendar.durationMillis(null, true));
    }

    @Test
    public void noRuleKeepsNone() {
        assertEquals(CalendarEvent.Recurrence.NONE, ruled(null).getRecurrence());
        assertEquals(CalendarEvent.Recurrence.NONE, ruled("").getRecurrence());
    }

    @Test
    public void dailyAndWeeklyAreMapped() {
        assertEquals(CalendarEvent.Recurrence.DAILY, ruled("FREQ=DAILY").getRecurrence());
        assertEquals(CalendarEvent.Recurrence.WEEKLY, ruled("FREQ=WEEKLY").getRecurrence());
        assertEquals(CalendarEvent.Recurrence.WEEKLY, ruled("FREQ=WEEKLY;BYDAY=MO").getRecurrence());
    }

    @Test
    public void weeklyOnOtherDaysBecomesCustom() {
        CalendarEvent event = ruled("FREQ=WEEKLY;BYDAY=MO,WE,FR");

        assertEquals(CalendarEvent.Recurrence.CUSTOM, event.getRecurrence());
        assertEquals(Arrays.asList(1, 3, 5), event.getWeekdays());
    }

    @Test
    public void ordinalPrefixOnDayCodeIsIgnored() {
        CalendarEvent event = ruled("FREQ=WEEKLY;BYDAY=1MO,-1FR");

        assertEquals(Arrays.asList(1, 5), event.getWeekdays());
    }

    @Test
    public void unsupportedRulesStayNone() {
        assertEquals(CalendarEvent.Recurrence.NONE, ruled("FREQ=MONTHLY").getRecurrence());
        assertEquals(CalendarEvent.Recurrence.NONE, ruled("FREQ=YEARLY").getRecurrence());
        assertEquals(CalendarEvent.Recurrence.NONE, ruled("FREQ=DAILY;INTERVAL=2").getRecurrence());
    }

    @Test
    public void ruleOfWritesBackWhatApplyRuleReads() {
        CalendarEvent daily = CalendarEvent.create("d", null, monday(), monday() + HOUR);
        daily.setRecurrence(CalendarEvent.Recurrence.DAILY);
        assertEquals("FREQ=DAILY", DeviceCalendar.ruleOf(daily));

        CalendarEvent custom = CalendarEvent.create("c", null, monday(), monday() + HOUR);
        custom.setRecurrence(CalendarEvent.Recurrence.CUSTOM);
        custom.setWeekdays(Arrays.asList(2, 7));
        assertEquals("FREQ=WEEKLY;BYDAY=TU,SU", DeviceCalendar.ruleOf(custom));

        custom.setWeekdays(Collections.<Integer>emptyList());
        assertNull(DeviceCalendar.ruleOf(custom));

        CalendarEvent none = CalendarEvent.create("n", null, monday(), monday() + HOUR);
        assertNull(DeviceCalendar.ruleOf(none));
    }

    @Test
    public void untilEndsWeeklySeries() {
        // Thu hai 2026-11-16, lap moi thu hai, ket thuc 2026-11-30.
        CalendarEvent event = ruled("FREQ=WEEKLY;UNTIL=20261130T170000Z");

        assertEquals(LocalDate.of(2026, 11, 30), event.getRepeatUntil());
        assertTrue(CalendarRecurrence.occursOn(event, LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 11, 16)));
        assertFalse(CalendarRecurrence.occursOn(event, LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 11, 16)));
    }

    @Test
    public void countEndsWeeklySeriesByWeeks() {
        // 3 lan: 16/11, 23/11, 30/11.
        CalendarEvent event = ruled("FREQ=WEEKLY;COUNT=3");

        assertEquals(LocalDate.of(2026, 11, 30), event.getRepeatUntil());
        assertFalse(CalendarRecurrence.occursOn(event, LocalDate.of(2026, 12, 7),
                LocalDate.of(2026, 11, 16)));
    }

    @Test
    public void countEndsDailySeriesByDays() {
        CalendarEvent event = ruled("FREQ=DAILY;COUNT=5");

        assertEquals(LocalDate.of(2026, 11, 20), event.getRepeatUntil());
    }

    @Test
    public void seriesWithoutEndIsUnbounded() {
        assertNull(ruled("FREQ=WEEKLY").getRepeatUntil());
    }

    @Test
    public void untilIsWrittenBack() {
        CalendarEvent event = ruled("FREQ=WEEKLY;UNTIL=20261130T170000Z");
        String rule = DeviceCalendar.ruleOf(event);

        assertTrue(rule.startsWith("FREQ=WEEKLY;UNTIL="));
    }

    @Test
    public void rdateRoundTripsCustomDates() {
        CalendarEvent custom = CalendarEvent.create("c", null, monday(), monday() + HOUR);
        custom.setRecurrence(CalendarEvent.Recurrence.CUSTOM);
        custom.setCustomDates(Arrays.asList(
                LocalDate.of(2026, 11, 16),
                LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 12, 3)));

        assertNull(DeviceCalendar.ruleOf(custom));

        String rdate = DeviceCalendar.rdateOf(custom);
        assertEquals(true, rdate != null && rdate.contains("20261120T090000,20261203T090000"));

        CalendarEvent read = CalendarEvent.create("r", null, monday(), monday() + HOUR);
        DeviceCalendar.applyRdate(read, rdate, monday());

        assertEquals(CalendarEvent.Recurrence.CUSTOM, read.getRecurrence());
        assertEquals(custom.getCustomDates(), read.getCustomDates());
    }
}
