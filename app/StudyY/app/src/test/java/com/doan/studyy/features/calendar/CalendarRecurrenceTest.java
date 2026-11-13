package com.doan.studyy.features.calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.calendar.data.CalendarEvent;
import com.doan.studyy.features.calendar.data.CalendarRecurrence;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Test logic lap lich thuan JVM (khong can Android runtime, khong can
 * {@code SharedPreferences}).
 *
 * <p>Ham duoc test la {@link CalendarRecurrence#occursOn} — ham ma
 * {@code CalendarRepository.getForDay} goi cho tung su kien. Test dung mot mui
 * gio co dinh de khong phu thuoc mui gio cua may chay CI.
 */
public class CalendarRecurrenceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    /** Thu 4, 05/11/2025 (2025-11-05 la thu tu). */
    private static final LocalDate WEDNESDAY = LocalDate.of(2025, 11, 5);

    // ---------------------------------------------------------------- helpers

    private static CalendarEvent event(
            LocalDate startDay,
            CalendarEvent.Recurrence recurrence,
            Integer... weekdays
    ) {
        ZonedDateTime start = startDay.atTime(LocalTime.of(9, 0)).atZone(ZONE);
        ZonedDateTime end = startDay.atTime(LocalTime.of(10, 30)).atZone(ZONE);

        CalendarEvent event = CalendarEvent.create(
                "Hoc nhom",
                null,
                start.toInstant().toEpochMilli(),
                end.toInstant().toEpochMilli()
        );
        event.setRecurrence(recurrence);
        event.setWeekdays(new ArrayList<>(Arrays.asList(weekdays)));
        return event;
    }

    private static LocalDate startDate(CalendarEvent event) {
        return CalendarRecurrence.dateOf(event.getStartMillis(), ZONE);
    }

    private static boolean occursOn(CalendarEvent event, LocalDate day) {
        return CalendarRecurrence.occursOn(event, day, startDate(event));
    }

    // -------------------------------------------------------------------- NONE

    @Test
    public void noneOccursOnlyOnStartDay() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.NONE);

        assertTrue(occursOn(event, WEDNESDAY));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
        assertFalse(occursOn(event, WEDNESDAY.minusDays(1)));
        assertFalse(occursOn(event, WEDNESDAY.plusWeeks(1)));
    }

    // ------------------------------------------------------------------ DAILY

    @Test
    public void dailyOccursEveryDayFromStart() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.DAILY);

        assertTrue(occursOn(event, WEDNESDAY));
        assertTrue(occursOn(event, WEDNESDAY.plusDays(1)));
        assertTrue(occursOn(event, WEDNESDAY.plusDays(10)));
        assertTrue(occursOn(event, WEDNESDAY.plusMonths(3)));
    }

    @Test
    public void recurrenceNeverOccursBeforeStartDay() {
        for (CalendarEvent.Recurrence recurrence : CalendarEvent.Recurrence.values()) {
            CalendarEvent event = event(WEDNESDAY, recurrence, 4);

            assertFalse("kieu " + recurrence + " khong duoc tra ngay truoc start",
                    occursOn(event, WEDNESDAY.minusDays(1)));
            assertFalse("kieu " + recurrence + " khong duoc tra ngay truoc start",
                    occursOn(event, WEDNESDAY.minusWeeks(4)));
        }
    }

    // ----------------------------------------------------------------- WEEKLY

    @Test
    public void weeklyOccursOnSameWeekdayOnly() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.WEEKLY);

        assertTrue(occursOn(event, WEDNESDAY));
        assertTrue(occursOn(event, WEDNESDAY.plusWeeks(1)));
        assertTrue(occursOn(event, WEDNESDAY.plusWeeks(6)));

        // Cac ngay khac trong cung tuan khong duoc tra ve.
        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(3)));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(6)));
    }

    // ----------------------------------------------------------------- CUSTOM

    @Test
    public void customOccursOnlyOnSelectedWeekdays() {
        // Thu 2 (1) va thu 6 (5).
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM, 1, 5);

        LocalDate monday = WEDNESDAY.plusDays(5);      // 10/11/2025 la thu 2
        LocalDate friday = WEDNESDAY.plusDays(2);      // 07/11/2025 la thu 6

        assertEquals(java.time.DayOfWeek.MONDAY, monday.getDayOfWeek());
        assertEquals(java.time.DayOfWeek.FRIDAY, friday.getDayOfWeek());

        assertTrue(occursOn(event, monday));
        assertTrue(occursOn(event, friday));
        assertTrue(occursOn(event, monday.plusWeeks(2)));
        assertTrue(occursOn(event, friday.plusWeeks(3)));

        // Thu 3, 4, 7, CN khong duoc chon.
        assertFalse(occursOn(event, WEDNESDAY));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(3)));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(6)));
    }

    @Test
    public void customWithSingleWeekdayBehavesLikeWeekly() {
        CalendarEvent custom = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM, 3);
        CalendarEvent weekly = event(WEDNESDAY, CalendarEvent.Recurrence.WEEKLY);

        for (int i = 0; i < 21; i++) {
            LocalDate day = WEDNESDAY.plusDays(i);
            assertEquals("ngay " + day, occursOn(weekly, day), occursOn(custom, day));
        }
    }

    @Test
    public void customWithoutWeekdaysFallsBackToStartDay() {
        // Nguoi dung chon "tuy chon" nhung khong tick thu nao: khong duoc bien
        // mat su kien khoi lich, chi hien o dung ngay bat dau.
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM);

        assertTrue(occursOn(event, WEDNESDAY));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
        assertFalse(occursOn(event, WEDNESDAY.plusWeeks(1)));
    }

    @Test
    public void customWeekdaysOutsideRangeAreIgnored() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM, 0, 8, -1, 3);

        // Chi thu 4 (3) hop le.
        assertEquals(Arrays.asList(3), event.getWeekdays());
        assertTrue(occursOn(event, WEDNESDAY));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
    }

    // ------------------------------------------------------------- copyOn

    @Test
    public void copyOnMovesDateButKeepsTimeAndIdentity() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.DAILY);
        LocalDate target = WEDNESDAY.plusDays(10);

        CalendarEvent copy = CalendarRecurrence.copyOn(event, target, ZONE);

        assertEquals(event.getId(), copy.getId());
        assertEquals(event.getTitle(), copy.getTitle());
        assertEquals(target, CalendarRecurrence.dateOf(copy.getStartMillis(), ZONE));
        assertEquals(LocalTime.of(9, 0), timeOf(copy.getStartMillis()));
        assertEquals(LocalTime.of(10, 30), timeOf(copy.getEndMillis()));

        // Ban sao khong duoc lam thay doi su kien goc.
        assertEquals(WEDNESDAY, CalendarRecurrence.dateOf(event.getStartMillis(), ZONE));
    }

    @Test
    public void copyOnKeepsDurationForOvernightEvent() {
        // 23:00 - 01:00: do dai phai giu nguyen 2 gio khi doi ngay.
        ZonedDateTime start = WEDNESDAY.atTime(LocalTime.of(23, 0)).atZone(ZONE);
        ZonedDateTime end = WEDNESDAY.plusDays(1).atTime(LocalTime.of(1, 0)).atZone(ZONE);

        CalendarEvent event = CalendarEvent.create(
                "Hoc dem",
                null,
                start.toInstant().toEpochMilli(),
                end.toInstant().toEpochMilli());

        LocalDate target = WEDNESDAY.plusDays(3);
        CalendarEvent copy = CalendarRecurrence.copyOn(event, target, ZONE);

        assertEquals(LocalTime.of(23, 0), timeOf(copy.getStartMillis()));
        assertEquals(LocalTime.of(1, 0), timeOf(copy.getEndMillis()));
        assertEquals(2 * 60 * 60 * 1000L, copy.getEndMillis() - copy.getStartMillis());
    }

    @Test
    public void weekdayValueMatchesJavaTimeConvention() {
        // 1 = thu 2 ... 7 = chu nhat, dung voi java.time (khac Calendar cu).
        assertEquals(1, CalendarRecurrence.weekdayValue(LocalDate.of(2025, 11, 3)));
        assertEquals(3, CalendarRecurrence.weekdayValue(WEDNESDAY));
        assertEquals(7, CalendarRecurrence.weekdayValue(LocalDate.of(2025, 11, 9)));
    }

    // ------------------------------------------------------------- repository-like

    @Test
    public void dayExpansionMatchesRepositoryContract() {
        // Mo phong dung vong lap ma CalendarRepository.getForDay chay: duyet 7
        // ngay trong tuan va chi lay ngay thoa man.
        List<CalendarEvent> events = Arrays.asList(
                event(WEDNESDAY, CalendarEvent.Recurrence.NONE),
                event(WEDNESDAY, CalendarEvent.Recurrence.DAILY),
                event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM, 2)
        );

        List<LocalDate> matches = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = WEDNESDAY.plusDays(i);
            for (CalendarEvent event : events) {
                if (occursOn(event, day)) {
                    matches.add(day);
                    break;
                }
            }
        }

        // NONE chi thu 4, DAILY moi ngay, CUSTOM thu 3 -> ca 7 ngay deu co su kien.
        assertEquals(7, matches.size());
        assertEquals(WEDNESDAY, matches.get(0));
        assertEquals(WEDNESDAY.plusDays(6), matches.get(6));
    }

    @Test
    public void duplicateDeepCopiesWeekdayList() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM, 1, 5);
        CalendarEvent copy = event.duplicate();

        copy.setWeekdays(Arrays.asList(2));

        assertEquals(Arrays.asList(1, 5), event.getWeekdays());
        assertEquals(Arrays.asList(2), copy.getWeekdays());
        assertNotEquals(event.getWeekdays(), copy.getWeekdays());
    }

    @Test
    public void eventWithoutRecurrenceDefaultsToNone() {
        CalendarEvent event = new CalendarEvent();

        assertNotNull(event.getRecurrence());
        assertEquals(CalendarEvent.Recurrence.NONE, event.getRecurrence());
        assertNotNull(event.getWeekdays());
        assertTrue(event.getWeekdays().isEmpty());
        assertFalse(event.getId().isEmpty());
    }

    private static LocalTime timeOf(long millis) {
        return java.time.Instant.ofEpochMilli(millis).atZone(ZONE).toLocalTime();
    }
}