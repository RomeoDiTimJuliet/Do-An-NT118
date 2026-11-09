package com.doan.studyy.core.utils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DurationFormatTest {

    // ------------------------------------------------------------------ clock

    @Test
    public void clockPadsEveryPart() {
        assertEquals("00:00:00", DurationFormat.clock(0));
        assertEquals("00:00:05", DurationFormat.clock(5));
        assertEquals("00:01:05", DurationFormat.clock(65));
        assertEquals("01:02:03", DurationFormat.clock(3723));
    }

    @Test
    public void clockDoesNotWrapAtTwentyFourHours() {
        // Phien hoc 1 tieng khong duoc hien "01:00:00"; phien 30 tieng cung vay.
        assertEquals("30:00:00", DurationFormat.clock(108_000));
    }

    @Test
    public void clockNeverShowsNegativeTime() {
        // Du lieu am chi co the den tu bug; hien "-00:01" se lam nguoi dung
        // hoang hon hon la hien 0.
        assertEquals("00:00:00", DurationFormat.clock(-1));
        assertEquals("00:00:00", DurationFormat.clock(-9999));
    }

    // ---------------------------------------------------------- shortDuration

    @Test
    public void shortDurationUnderOneMinuteIsSpelledOut() {
        assertEquals("dưới 1 phút", DurationFormat.shortDuration(0));
        assertEquals("dưới 1 phút", DurationFormat.shortDuration(20));
        assertEquals("dưới 1 phút", DurationFormat.shortDuration(59));
    }

    @Test
    public void shortDurationOmitsHoursWhenZero() {
        assertEquals("1 phút", DurationFormat.shortDuration(60));
        assertEquals("5 phút", DurationFormat.shortDuration(300));
        assertEquals("59 phút", DurationFormat.shortDuration(3599));
    }

    @Test
    public void shortDurationPadsMinutesWhenHoursPresent() {
        assertEquals("1 giờ 05 phút", DurationFormat.shortDuration(3900));
        assertEquals("2 giờ 00 phút", DurationFormat.shortDuration(7200));
    }

    // -------------------------------------------------------- summaryDuration

    @Test
    public void summaryDurationMatchesClockFormat() {
        assertEquals("00:00:30", DurationFormat.summaryDuration(30));
        assertEquals("01:23:45", DurationFormat.summaryDuration(5025));
    }
}
