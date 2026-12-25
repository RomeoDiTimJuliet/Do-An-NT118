package com.studyy.study.service.statistics;

import com.studyy.study.dto.StudySessionDTO.StudyStatisticsResponse;
import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.service.statistics.StudyStatisticsCalculator.Interval;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudyStatisticsCalculatorTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final YearMonth NOV = YearMonth.of(2026, 11);

    /** 16/11/2026 21:00 theo gio Viet Nam. */
    private static final Instant NOW =
            ZonedDateTime.of(2026, 11, 16, 21, 0, 0, 0, ZONE).toInstant();

    private static Instant at(int day, int hour, int minute) {
        return ZonedDateTime.of(2026, 11, day, hour, minute, 0, 0, ZONE).toInstant();
    }

    private static StudyStatisticsResponse compute(Interval... intervals) {
        return StudyStatisticsCalculator.compute(List.of(intervals), NOV, NOW, ZONE);
    }

    @Test
    void emptyInputGivesZerosAndFixedSizedLists() {

        StudyStatisticsResponse r = compute();

        assertEquals(0, r.monthTotalSeconds());
        assertEquals(0, r.monthActiveDays());
        assertEquals(16, r.monthElapsedDays());
        assertEquals(24, r.monthHourSeconds().size());
        assertEquals(7, r.last7DaysSeconds().size());
    }

    @Test
    void splitsByTypeForTodayAndMonth() {

        StudyStatisticsResponse r = compute(
                new Interval(at(16, 8, 0), at(16, 8, 30), StudyActivityType.FLASHCARD),
                new Interval(at(16, 9, 0), at(16, 9, 10), StudyActivityType.TEST),
                new Interval(at(10, 9, 0), at(10, 10, 0), StudyActivityType.GROUP_STUDY)
        );

        assertEquals(1800, r.todayFlashcardSeconds());
        assertEquals(600, r.todayTestSeconds());
        assertEquals(2400, r.todayTotalSeconds());
        assertEquals(0, r.todayGroupStudySeconds());

        assertEquals(3600, r.monthGroupStudySeconds());
        assertEquals(6000, r.monthTotalSeconds());
        assertEquals(2, r.monthActiveDays());
    }

    @Test
    void sessionAcrossMidnightIsSplitBetweenTwoDays() {

        StudyStatisticsResponse r = compute(
                new Interval(at(15, 23, 50), at(16, 0, 20), StudyActivityType.OUTSIDE_STUDY)
        );

        assertEquals(1200, r.todayTotalSeconds());
        assertEquals(1800, r.monthTotalSeconds());
        assertEquals(2, r.monthActiveDays());

        List<Long> recent = r.last7DaysSeconds();
        assertEquals(600, recent.get(5));
        assertEquals(1200, recent.get(6));
    }

    @Test
    void sessionSpanningHoursFillsEachHourBucket() {

        StudyStatisticsResponse r = compute(
                new Interval(at(12, 8, 30), at(12, 10, 15), StudyActivityType.FLASHCARD)
        );

        assertEquals(1800, r.monthHourSeconds().get(8));
        assertEquals(3600, r.monthHourSeconds().get(9));
        assertEquals(900, r.monthHourSeconds().get(10));
        assertEquals(0, r.monthHourSeconds().get(11));
    }

    @Test
    void intervalIsClippedAtNow() {

        StudyStatisticsResponse r = compute(
                new Interval(at(16, 20, 30), at(16, 23, 0), StudyActivityType.TEST)
        );

        assertEquals(1800, r.todayTotalSeconds());
    }

    @Test
    void pastMonthCountsAllDaysAndIgnoresOtherMonths() {

        StudyStatisticsResponse r = StudyStatisticsCalculator.compute(
                List.of(
                        new Interval(
                                ZonedDateTime.of(2026, 10, 5, 9, 0, 0, 0, ZONE).toInstant(),
                                ZonedDateTime.of(2026, 10, 5, 10, 0, 0, 0, ZONE).toInstant(),
                                StudyActivityType.FLASHCARD),
                        new Interval(at(3, 9, 0), at(3, 10, 0), StudyActivityType.FLASHCARD)
                ),
                YearMonth.of(2026, 10),
                NOW,
                ZONE
        );

        assertEquals(31, r.monthElapsedDays());
        assertEquals(3600, r.monthTotalSeconds());
        assertEquals(1, r.monthActiveDays());
        assertEquals(0, r.todayTotalSeconds());
    }

    // ---------------------------------------------------- ngay / tuan duoc chon

    private static StudyStatisticsResponse computeFor(
            YearMonth month, java.time.LocalDate date, Interval... intervals) {
        return StudyStatisticsCalculator.compute(List.of(intervals), month, NOW, ZONE, date);
    }

    @Test
    void defaultDateIsTodayAndMatchesTodayFields() {

        StudyStatisticsResponse r = compute(
                new Interval(at(16, 8, 0), at(16, 8, 30), StudyActivityType.FLASHCARD));

        assertEquals(java.time.LocalDate.of(2026, 11, 16), r.date());
        assertEquals(r.todayTotalSeconds(), r.dayTotalSeconds());
        assertEquals(1800, r.dayFlashcardSeconds());
        assertEquals(1800, r.dayHourSeconds().get(8));
        assertEquals(24, r.dayHourSeconds().size());
    }

    @Test
    void pickedPastDayReportsOnlyThatDayByTypeAndHour() {

        StudyStatisticsResponse r = computeFor(NOV, java.time.LocalDate.of(2026, 11, 10),
                new Interval(at(10, 9, 0), at(10, 10, 30), StudyActivityType.TEST),
                new Interval(at(10, 14, 0), at(10, 14, 20), StudyActivityType.GROUP_STUDY),
                new Interval(at(11, 9, 0), at(11, 10, 0), StudyActivityType.TEST));

        assertEquals(java.time.LocalDate.of(2026, 11, 10), r.date());
        assertEquals(5400, r.dayTestSeconds());
        assertEquals(1200, r.dayGroupStudySeconds());
        assertEquals(6600, r.dayTotalSeconds());
        assertEquals(3600, r.dayHourSeconds().get(9));
        assertEquals(1800, r.dayHourSeconds().get(10));
        assertEquals(1200, r.dayHourSeconds().get(14));
        assertEquals(0, r.todayTotalSeconds());
    }

    @Test
    void sessionAcrossMidnightSplitsBetweenPickedDayAndNext() {

        StudyStatisticsResponse r = computeFor(NOV, java.time.LocalDate.of(2026, 11, 14),
                new Interval(at(14, 23, 50), at(15, 0, 20), StudyActivityType.OUTSIDE_STUDY));

        assertEquals(600, r.dayTotalSeconds());
        assertEquals(600, r.dayHourSeconds().get(23));
        assertEquals(0, r.dayHourSeconds().get(0));
    }

    @Test
    void weekStartsOnMondayAndListsSevenDays() {

        // 16/11/2026 la Thu Hai; 12/11 la Thu Nam cua tuan bat dau 9/11.
        StudyStatisticsResponse r = computeFor(NOV, java.time.LocalDate.of(2026, 11, 12),
                new Interval(at(9, 8, 0), at(9, 9, 0), StudyActivityType.FLASHCARD),
                new Interval(at(12, 8, 0), at(12, 8, 30), StudyActivityType.TEST),
                new Interval(at(15, 20, 0), at(15, 20, 10), StudyActivityType.TEST),
                new Interval(at(16, 8, 0), at(16, 9, 0), StudyActivityType.TEST));

        assertEquals(java.time.LocalDate.of(2026, 11, 9), r.weekStart());
        assertEquals(7, r.weekDaySeconds().size());
        assertEquals(3600, r.weekDaySeconds().get(0));
        assertEquals(1800, r.weekDaySeconds().get(3));
        assertEquals(600, r.weekDaySeconds().get(6));
        assertEquals(3600 + 1800 + 600, r.weekTotalSeconds());
        assertEquals(7, r.weekElapsedDays());
    }

    @Test
    void weekSpanningTwoMonthsCountsDaysFromBothMonths() {

        // Tuan 26/10 - 1/11/2026, hoi trong thang 11.
        StudyStatisticsResponse r = StudyStatisticsCalculator.compute(
                List.of(
                        new Interval(
                                ZonedDateTime.of(2026, 10, 30, 9, 0, 0, 0, ZONE).toInstant(),
                                ZonedDateTime.of(2026, 10, 30, 10, 0, 0, 0, ZONE).toInstant(),
                                StudyActivityType.FLASHCARD),
                        new Interval(at(1, 9, 0), at(1, 9, 30), StudyActivityType.FLASHCARD)),
                NOV, NOW, ZONE, java.time.LocalDate.of(2026, 11, 1));

        assertEquals(java.time.LocalDate.of(2026, 10, 26), r.weekStart());
        assertEquals(3600, r.weekDaySeconds().get(4));
        assertEquals(1800, r.weekDaySeconds().get(6));
        assertEquals(5400, r.weekTotalSeconds());
        assertEquals(7, r.weekElapsedDays());
    }

    @Test
    void currentWeekElapsedCountsUpToToday() {

        // NOW = Thu Hai 16/11 -> tuan hien tai moi troi qua 1 ngay.
        StudyStatisticsResponse r = compute();

        assertEquals(java.time.LocalDate.of(2026, 11, 16), r.weekStart());
        assertEquals(1, r.weekElapsedDays());
    }

    @Test
    void futureWeekHasNoElapsedDaysAndNoTime() {

        StudyStatisticsResponse r = computeFor(NOV, java.time.LocalDate.of(2026, 11, 25),
                new Interval(at(16, 8, 0), at(16, 9, 0), StudyActivityType.TEST));

        assertEquals(0, r.weekElapsedDays());
        assertEquals(0, r.weekTotalSeconds());
        assertEquals(0, r.dayTotalSeconds());
    }

    @Test
    void weekElapsedDaysHelperClamps() {

        java.time.LocalDate monday = java.time.LocalDate.of(2026, 11, 9);

        assertEquals(7, StudyStatisticsCalculator.weekElapsedDays(monday, monday.plusDays(20)));
        assertEquals(3, StudyStatisticsCalculator.weekElapsedDays(monday, monday.plusDays(2)));
        assertEquals(0, StudyStatisticsCalculator.weekElapsedDays(monday, monday.minusDays(1)));
    }
}
