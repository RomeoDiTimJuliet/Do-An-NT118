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
 * Test logic lặp lịch thuần JVM (không cần Android runtime, không cần
 * {@code SharedPreferences}).
 *
 * <p>Hàm được test là {@link CalendarRecurrence#occursOn} — hàm mà
 * {@code CalendarRepository.getForDay} gọi cho từng sự kiện. Test dùng một múi
 * giờ cố định để không phụ thuộc múi giờ của máy chạy CI.
 */
public class CalendarRecurrenceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    /** Thứ 4, 05/11/2025 (2025-11-05 là thứ tư). */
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

    // ------------------------------------------------------- CUSTOM (ngày cụ thể)

    @Test
    public void customDatesOccurOnlyOnPickedDays() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM);
        LocalDate second = WEDNESDAY.plusDays(9);
        event.setCustomDates(Arrays.asList(second, WEDNESDAY, second));

        assertEquals(Arrays.asList(WEDNESDAY, second), event.getCustomDates());
        assertTrue(occursOn(event, WEDNESDAY));
        assertTrue(occursOn(event, second));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
        // Cùng thứ với ngày đã chọn nhưng không được chọn: không lặp tuần.
        assertFalse(occursOn(event, WEDNESDAY.plusWeeks(1)));
        assertFalse(occursOn(event, second.plusWeeks(1)));
    }

    @Test
    public void customDatesSurviveDuplicate() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM);
        event.setCustomDates(Arrays.asList(WEDNESDAY, WEDNESDAY.plusDays(3)));

        assertEquals(event.getCustomDates(), event.duplicate().getCustomDates());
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

        // Các ngày khác trong cùng tuần không được trả về.
        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(3)));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(6)));
    }

    @Test
    public void weeklyWithWeekdaysOccursOnEachPickedWeekday() {
        // Thứ 2 (1), thứ 4 (3), thứ 6 (5); bắt đầu từ thứ 4 05/11/2025.
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.WEEKLY, 1, 3, 5);

        assertTrue(occursOn(event, WEDNESDAY));
        assertTrue(occursOn(event, WEDNESDAY.plusDays(2)));
        assertTrue(occursOn(event, WEDNESDAY.plusDays(5)));
        assertTrue(occursOn(event, WEDNESDAY.plusWeeks(4)));

        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(3)));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(4)));
        assertFalse(occursOn(event, WEDNESDAY.minusDays(2)));
    }

    @Test
    public void weeklyWithoutWeekdaysKeepsStartWeekday() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.WEEKLY);

        assertTrue(occursOn(event, WEDNESDAY.plusWeeks(2)));
        assertFalse(occursOn(event, WEDNESDAY.plusWeeks(2).plusDays(1)));
    }

    @Test
    public void repeatUntilIsInclusiveAndStopsLaterDays() {
        LocalDate until = WEDNESDAY.plusDays(10);

        CalendarEvent daily = event(WEDNESDAY, CalendarEvent.Recurrence.DAILY);
        daily.setRepeatUntil(until);
        assertTrue(occursOn(daily, until));
        assertFalse(occursOn(daily, until.plusDays(1)));

        CalendarEvent weekly = event(WEDNESDAY, CalendarEvent.Recurrence.WEEKLY, 3);
        weekly.setRepeatUntil(until);
        assertTrue(occursOn(weekly, WEDNESDAY.plusWeeks(1)));
        assertFalse(occursOn(weekly, WEDNESDAY.plusWeeks(2)));
    }

    @Test
    public void noRepeatUntilMeansForever() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.DAILY);
        event.setRepeatUntil(null);

        assertTrue(occursOn(event, WEDNESDAY.plusYears(5)));
    }

    @Test
    public void startDateInThePastStillExpandsFromThatDay() {
        LocalDate past = LocalDate.now().minusMonths(2);
        CalendarEvent event = event(past, CalendarEvent.Recurrence.DAILY);

        assertTrue(occursOn(event, past));
        assertTrue(occursOn(event, past.plusDays(20)));
        assertFalse(occursOn(event, past.minusDays(1)));
    }

    @Test
    public void firstWeeklyDaySkipsToFirstPickedWeekday() {
        // 05/11/2025 là thứ 4; chọn thứ 6 (5) và CN (7) -> thứ 6 07/11.
        assertEquals(WEDNESDAY.plusDays(2),
                CalendarRecurrence.firstWeeklyDay(WEDNESDAY, Arrays.asList(5, 7)));
        // Ngày bắt đầu đã là một thứ được chọn: giữ nguyên.
        assertEquals(WEDNESDAY,
                CalendarRecurrence.firstWeeklyDay(WEDNESDAY, Arrays.asList(3, 5)));
        // Chọn thứ 2 (1): sang tuần sau, 10/11.
        assertEquals(WEDNESDAY.plusDays(5),
                CalendarRecurrence.firstWeeklyDay(WEDNESDAY, Arrays.asList(1)));
    }

    // ----------------------------------------------------------------- CUSTOM

    @Test
    public void customOccursOnlyOnSelectedWeekdays() {
        // Thứ 2 (1) và thứ 6 (5).
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM, 1, 5);

        LocalDate monday = WEDNESDAY.plusDays(5);      // 10/11/2025 la thu 2
        LocalDate friday = WEDNESDAY.plusDays(2);      // 07/11/2025 la thu 6

        assertEquals(java.time.DayOfWeek.MONDAY, monday.getDayOfWeek());
        assertEquals(java.time.DayOfWeek.FRIDAY, friday.getDayOfWeek());

        assertTrue(occursOn(event, monday));
        assertTrue(occursOn(event, friday));
        assertTrue(occursOn(event, monday.plusWeeks(2)));
        assertTrue(occursOn(event, friday.plusWeeks(3)));

        // Thứ 3, 4, 7, CN không được chọn.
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
        // Người dùng chọn "tùy chọn" nhưng không tick thứ nào: không được biến
        // mất sự kiện khỏi lịch, chỉ hiện ở đúng ngày bắt đầu.
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM);

        assertTrue(occursOn(event, WEDNESDAY));
        assertFalse(occursOn(event, WEDNESDAY.plusDays(1)));
        assertFalse(occursOn(event, WEDNESDAY.plusWeeks(1)));
    }

    @Test
    public void customWeekdaysOutsideRangeAreIgnored() {
        CalendarEvent event = event(WEDNESDAY, CalendarEvent.Recurrence.CUSTOM, 0, 8, -1, 3);

        // Chỉ thứ 4 (3) hợp lệ.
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

        // Bản sao không được làm thay đổi sự kiện gốc.
        assertEquals(WEDNESDAY, CalendarRecurrence.dateOf(event.getStartMillis(), ZONE));
    }

    @Test
    public void copyOnKeepsDurationForOvernightEvent() {
        // 23:00 - 01:00: độ dài phải giữ nguyên 2 giờ khi đổi ngày.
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
        // 1 = thứ 2 ... 7 = chủ nhật, đúng với java.time (khác Calendar cũ).
        assertEquals(1, CalendarRecurrence.weekdayValue(LocalDate.of(2025, 11, 3)));
        assertEquals(3, CalendarRecurrence.weekdayValue(WEDNESDAY));
        assertEquals(7, CalendarRecurrence.weekdayValue(LocalDate.of(2025, 11, 9)));
    }

    // ------------------------------------------------------------- repository-like

    @Test
    public void dayExpansionMatchesRepositoryContract() {
        // Mô phỏng đúng vòng lặp mà CalendarRepository.getForDay chạy: duyệt 7
        // ngày trong tuần và chỉ lấy ngày thỏa mãn.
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

        // NONE chỉ thứ 4, DAILY mỗi ngày, CUSTOM thứ 3 -> cả 7 ngày đều có sự kiện.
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