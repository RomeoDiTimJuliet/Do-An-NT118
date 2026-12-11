package com.doan.studyy.features.home;

import static org.junit.Assert.assertEquals;

import com.doan.studyy.features.home.viewmodel.HomeViewModel;

import org.junit.Test;

public class HomeGreetingTest {

    @Test
    public void greetingUsesRequestedTimeRanges() {
        assertEquals("Cú đêm nhỉ!", HomeViewModel.greetingForHour(0));
        assertEquals("Cú đêm nhỉ!", HomeViewModel.greetingForHour(2));
        assertEquals("Chào buổi sáng", HomeViewModel.greetingForHour(3));
        assertEquals("Chào buổi sáng", HomeViewModel.greetingForHour(11));
        assertEquals("Chào buổi chiều", HomeViewModel.greetingForHour(12));
        assertEquals("Chào buổi chiều", HomeViewModel.greetingForHour(17));
        assertEquals("Chào buổi tối", HomeViewModel.greetingForHour(18));
        assertEquals("Chào buổi tối", HomeViewModel.greetingForHour(23));
    }
}
