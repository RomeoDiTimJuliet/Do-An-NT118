package com.doan.studyy.features.flashcard.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FlashcardDurationFormatTest {

    @Test
    public void formatsMinutesAndSeconds() {
        assertEquals("00:00", FlashcardResultsFragment.formatDuration(0));
        assertEquals("01:05", FlashcardResultsFragment.formatDuration(65));
        assertEquals("59:59", FlashcardResultsFragment.formatDuration(3599));
    }

    @Test
    public void addsHoursFromOneHour() {
        assertEquals("1:00:00", FlashcardResultsFragment.formatDuration(3600));
        assertEquals("2:03:04", FlashcardResultsFragment.formatDuration(7384));
    }

    @Test
    public void negativeIsTreatedAsZero() {
        assertEquals("00:00", FlashcardResultsFragment.formatDuration(-5));
    }
}
