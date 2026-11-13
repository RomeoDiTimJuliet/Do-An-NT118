package com.doan.studyy.features.study.sensor;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FaceDownDetectorTest {

    @Test
    public void orientationAndMotionMustBothConfirmWhenMotionExists() {
        assertTrue(FaceDownDetector.combineSignals(true, true, true, true));
        assertFalse(FaceDownDetector.combineSignals(true, false, true, true));
        assertFalse(FaceDownDetector.combineSignals(false, true, true, true));
    }

    @Test
    public void orientationOnlyDeviceUsesOrientation() {
        assertTrue(FaceDownDetector.combineSignals(true, true, false, false));
        assertFalse(FaceDownDetector.combineSignals(false, true, false, false));
    }

    @Test
    public void motionStabilityRequiresAQuietPeriod() {
        FaceDownDetector.MotionStability stability =
                new FaceDownDetector.MotionStability();

        assertFalse(stability.update(0f, 0f, -9.8f, 0L));
        assertFalse(stability.update(0f, 0f, -9.8f, 1100L));
        assertTrue(stability.update(0f, 0f, -9.8f, 1201L));
        assertFalse(stability.update(1.2f, 0f, -9.8f, 1202L));
    }

    @Test
    public void flatScreenFacingDownIsCovered() {
        assertTrue(FaceDownDetector.isScreenDown(0f, 0f, -9.8f));
    }

    @Test
    public void flatScreenFacingUpIsNotCovered() {
        assertFalse(FaceDownDetector.isScreenDown(0f, 0f, 9.8f));
    }

    @Test
    public void portraitPhoneIsNotTreatedAsScreenDown() {
        assertFalse(FaceDownDetector.isScreenDown(0f, 9.8f, 0f));
    }

    @Test
    public void tiltedPhoneIsNotTreatedAsScreenDown() {
        assertFalse(FaceDownDetector.isScreenDown(6.9f, 0f, -6.9f));
    }

    @Test
    public void invalidSensorMagnitudeIsIgnored() {
        assertFalse(FaceDownDetector.isScreenDown(0f, 0f, -2f));
    }
}
