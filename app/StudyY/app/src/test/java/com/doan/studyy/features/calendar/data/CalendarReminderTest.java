package com.doan.studyy.features.calendar.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Tính thời điểm nhắc lịch (thuần JVM, múi giờ cố định). */
public class CalendarReminderTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static long at(int y, int m, int d, int h, int min) {
        return ZonedDateTime.of(y, m, d, h, min, 0, 0, ZONE).toInstant().toEpochMilli();
    }

    private static CalendarEvent event(long start, Integer reminder) {
        CalendarEvent e = CalendarEvent.create("Học", null, start, start + 3_600_000L);
        e.setReminderMinutes(reminder);
        return e;
    }

    @Test
    public void noReminder_noDue() {
        List<CalendarReminder.Due> due = CalendarReminder.nextDue(
                Collections.singletonList(event(at(2026, 12, 8, 9, 0), null)),
                at(2026, 12, 7, 8, 0), ZONE);
        assertTrue(due.isEmpty());
    }

    @Test
    public void oneOff_triggersMinutesBeforeStart() {
        List<CalendarReminder.Due> due = CalendarReminder.nextDue(
                Collections.singletonList(event(at(2026, 12, 8, 9, 0), 15)),
                at(2026, 12, 7, 8, 0), ZONE);
        assertEquals(1, due.size());
        assertEquals(at(2026, 12, 8, 8, 45), due.get(0).triggerMillis);
    }

    @Test
    public void passedTrigger_skipped() {
        // đã quá giờ nhắc (8:45) nhưng chưa tới giờ bắt đầu: không nhắc nữa
        List<CalendarReminder.Due> due = CalendarReminder.nextDue(
                Collections.singletonList(event(at(2026, 12, 8, 9, 0), 15)),
                at(2026, 12, 8, 8, 50), ZONE);
        assertTrue(due.isEmpty());
    }

    @Test
    public void daily_picksNextOccurrence() {
        CalendarEvent e = event(at(2026, 12, 1, 9, 0), 30);
        e.setRecurrence(CalendarEvent.Recurrence.DAILY);
        // 9:10 ngày 7: lần 9:00 hôm nay đã qua -> lần kế là 8:30 ngày 8
        List<CalendarReminder.Due> due = CalendarReminder.nextDue(
                Collections.singletonList(e), at(2026, 12, 7, 9, 10), ZONE);
        assertEquals(1, due.size());
        assertEquals(at(2026, 12, 8, 8, 30), due.get(0).triggerMillis);
        assertEquals(LocalDate.of(2026, 12, 8),
                CalendarRecurrence.dateOf(due.get(0).event.getStartMillis(), ZONE));
    }

    @Test
    public void reminderOneDayBefore_crossesMidnight() {
        List<CalendarReminder.Due> due = CalendarReminder.nextDue(
                Collections.singletonList(event(at(2026, 12, 8, 9, 0), 1440)),
                at(2026, 12, 7, 8, 0), ZONE);
        assertEquals(at(2026, 12, 7, 9, 0), due.get(0).triggerMillis);
    }

    @Test
    public void earliestWins_andTiesAreGrouped() {
        CalendarEvent a = event(at(2026, 12, 8, 9, 0), 10);
        CalendarEvent b = event(at(2026, 12, 8, 9, 0), 10);
        CalendarEvent later = event(at(2026, 12, 8, 14, 0), 10);
        List<CalendarReminder.Due> due = CalendarReminder.nextDue(
                Arrays.asList(later, a, b), at(2026, 12, 7, 8, 0), ZONE);
        assertEquals(2, due.size());
        assertEquals(at(2026, 12, 8, 8, 50), due.get(0).triggerMillis);
    }
}
