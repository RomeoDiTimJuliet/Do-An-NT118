package com.doan.studyy.features.flashcard.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SwipeThresholdsTest {

    @Test
    public void deleteOnlyWhenSwipedLeftPastThreshold() {
        assertTrue(SwipeThresholds.shouldDelete(-400f, 1000f));
        assertFalse(SwipeThresholds.shouldDelete(-300f, 1000f));
        assertFalse(SwipeThresholds.shouldDelete(0f, 1000f));
        assertFalse(SwipeThresholds.shouldDelete(500f, 1000f));
    }

    @Test
    public void editOnlyWhenSwipedRightPastThreshold() {
        assertTrue(SwipeThresholds.shouldEdit(400f, 1000f));
        assertFalse(SwipeThresholds.shouldEdit(300f, 1000f));
        assertFalse(SwipeThresholds.shouldEdit(-500f, 1000f));
        assertFalse(SwipeThresholds.shouldEdit(500f, 0f));
    }

    @Test
    public void deleteIgnoredWhenWidthUnknown() {
        assertFalse(SwipeThresholds.shouldDelete(-500f, 0f));
    }

    @Test
    public void rateProgressIsClampedAndSigned() {
        assertEquals(0.5f, SwipeThresholds.rateProgress(150f, 1000f), 0.001f);
        assertEquals(-0.5f, SwipeThresholds.rateProgress(-150f, 1000f), 0.001f);
        assertEquals(1f, SwipeThresholds.rateProgress(900f, 1000f), 0.001f);
        assertEquals(-1f, SwipeThresholds.rateProgress(-900f, 1000f), 0.001f);
        assertEquals(0f, SwipeThresholds.rateProgress(100f, 0f), 0.001f);
    }

    @Test
    public void rateDirectionFollowsSwipeSide() {
        assertEquals(1, SwipeThresholds.rateDirection(350f, 1000f));
        assertEquals(-1, SwipeThresholds.rateDirection(-350f, 1000f));
        assertEquals(0, SwipeThresholds.rateDirection(200f, 1000f));
        assertEquals(0, SwipeThresholds.rateDirection(-200f, 1000f));
        assertEquals(0, SwipeThresholds.rateDirection(500f, 0f));
    }
}
