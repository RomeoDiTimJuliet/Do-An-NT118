package com.doan.studyy.features.statistics.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;

public class StatisticsPeriodTest {

    // 07/12/2026 là thứ Hai.
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    @Test
    public void weekStartIsMonday() {
        assertEquals(LocalDate.of(2026, 12, 7), StatisticsPeriod.weekStart(LocalDate.of(2026, 12, 7)));
        assertEquals(LocalDate.of(2026, 12, 7), StatisticsPeriod.weekStart(LocalDate.of(2026, 12, 13)));
        assertEquals(LocalDate.of(2026, 11, 30), StatisticsPeriod.weekStart(LocalDate.of(2026, 12, 6)));
        assertEquals(LocalDate.of(2026, 12, 28), StatisticsPeriod.weekStart(LocalDate.of(2027, 1, 3)));
    }

    @Test
    public void shiftDayNeverGoesPastToday() {
        assertEquals(LocalDate.of(2026, 12, 6), StatisticsPeriod.shiftDay(TODAY, -1, TODAY));
        assertEquals(TODAY, StatisticsPeriod.shiftDay(TODAY, 1, TODAY));
        assertEquals(TODAY, StatisticsPeriod.shiftDay(LocalDate.of(2026, 12, 6), 1, TODAY));
        assertEquals(TODAY, StatisticsPeriod.clampDay(LocalDate.of(2027, 1, 1), TODAY));
    }

    @Test
    public void shiftWeekMovesByWholeWeeksAndStopsAtCurrentWeek() {
        LocalDate thisWeek = StatisticsPeriod.weekStart(TODAY);
        assertEquals(LocalDate.of(2026, 11, 30), StatisticsPeriod.shiftWeek(thisWeek, -1, TODAY));
        assertEquals(thisWeek, StatisticsPeriod.shiftWeek(thisWeek, 1, TODAY));
        assertEquals(thisWeek, StatisticsPeriod.shiftWeek(LocalDate.of(2026, 11, 30), 1, TODAY));
        // Ngày giữa tuần vẫn quy về thứ Hai.
        assertEquals(LocalDate.of(2026, 11, 23), StatisticsPeriod.shiftWeek(LocalDate.of(2026, 12, 3), -1, TODAY));
    }

    @Test
    public void dayLabelMarksToday() {
        assertEquals("HÔM NAY · 07/12/2026", StatisticsPeriod.dayLabel(TODAY, TODAY));
        assertEquals("06/12/2026", StatisticsPeriod.dayLabel(LocalDate.of(2026, 12, 6), TODAY));
        assertEquals("05/01/2026", StatisticsPeriod.dateText(LocalDate.of(2026, 1, 5)));
    }

    @Test
    public void weekLabelShowsRangeOrCurrentWeek() {
        assertEquals("TUẦN NÀY", StatisticsPeriod.weekLabel(LocalDate.of(2026, 12, 7), TODAY));
        assertEquals("TUẦN NÀY", StatisticsPeriod.weekLabel(LocalDate.of(2026, 12, 10), TODAY));
        assertEquals("30/11 – 06/12/2026", StatisticsPeriod.weekLabel(LocalDate.of(2026, 11, 30), TODAY));
        assertEquals("28/12/2026 – 03/01/2027", StatisticsPeriod.weekLabel(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 2, 1)));
    }

    @Test
    public void currentWeekDetection() {
        assertTrue(StatisticsPeriod.isCurrentWeek(LocalDate.of(2026, 12, 13), TODAY));
        assertFalse(StatisticsPeriod.isCurrentWeek(LocalDate.of(2026, 12, 6), TODAY));
    }

    @Test
    public void axisLabelsFollowWeekFromMonday() {
        assertEquals("T2", StatisticsPeriod.weekdayAxisLabel(0));
        assertEquals("T7", StatisticsPeriod.weekdayAxisLabel(5));
        assertEquals("CN", StatisticsPeriod.weekdayAxisLabel(6));
    }

    @Test
    public void dailyAverageDividesByElapsedDaysOnly() {
        assertEquals(0L, StatisticsPeriod.dailyAverage(3600, 0));
        assertEquals(3600L, StatisticsPeriod.dailyAverage(3600, 1));
        assertEquals(900L, StatisticsPeriod.dailyAverage(3600, 4));
        assertEquals(514L, StatisticsPeriod.dailyAverage(3600, 7));
    }
}
