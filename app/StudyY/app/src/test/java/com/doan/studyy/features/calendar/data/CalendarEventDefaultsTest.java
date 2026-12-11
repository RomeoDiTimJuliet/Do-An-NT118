package com.doan.studyy.features.calendar.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalTime;

public class CalendarEventDefaultsTest {

    @Test
    public void startsAtNextHourAndDefaultsToOneHour() {
        int start = CalendarEventDefaults.startMinutes(LocalTime.of(8, 0));
        assertEquals(9 * 60, start);
        assertEquals(10 * 60, CalendarEventDefaults.endMinutes(start));

        assertEquals(9 * 60, CalendarEventDefaults.startMinutes(LocalTime.of(8, 42)));
        assertEquals(23 * 60, CalendarEventDefaults.startMinutes(LocalTime.of(23, 45)));
        assertEquals(23 * 60 + 59, CalendarEventDefaults.endMinutes(23 * 60));
    }
}
