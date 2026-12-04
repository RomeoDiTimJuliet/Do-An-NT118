package com.doan.studyy.features.test.tracking;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TestTimeServiceTest {

    @Test
    public void getRemainingMsHandlesZeroNegativeAndFutureEndTime() {
        assertEquals(0L, TestTimeService.getRemainingMs(0L, 1_000L));
        assertEquals(0L, TestTimeService.getRemainingMs(-500L, 1_000L));
        assertEquals(0L, TestTimeService.getRemainingMs(1_000L, 1_000L));
        assertEquals(0L, TestTimeService.getRemainingMs(1_000L, 2_500L));
        assertEquals(15_000L, TestTimeService.getRemainingMs(20_000L, 5_000L));
    }

    @Test
    public void formatRemainingTimeFormatsMinutesAndHours() {
        assertEquals("00:00", TestTimeService.formatRemainingTime(0L));
        assertEquals("00:00", TestTimeService.formatRemainingTime(-5_000L));
        assertEquals("00:05", TestTimeService.formatRemainingTime(5_000L));
        assertEquals("28:16", TestTimeService.formatRemainingTime((28 * 60 + 16) * 1000L));
        assertEquals("59:59", TestTimeService.formatRemainingTime((59 * 60 + 59) * 1000L));
        assertEquals("01:00:00", TestTimeService.formatRemainingTime(3600 * 1000L));
        assertEquals("02:03:04", TestTimeService.formatRemainingTime((2 * 3600 + 3 * 60 + 4) * 1000L));
    }

    @Test
    public void buildNotificationTextShowsCountdownOrExactTimeUpMessage() {
        String template = "Thời gian còn lại: %1$s";
        String timeUp = TestTimeService.TIME_UP_MESSAGE;

        assertEquals("Hết thời gian, quay lại nhận kết quả", timeUp);
        assertEquals(
                "Thời gian còn lại: 28:16",
                TestTimeService.buildNotificationText((28 * 60 + 16) * 1000L, template, timeUp)
        );
        assertEquals(
                "Hết thời gian, quay lại nhận kết quả",
                TestTimeService.buildNotificationText(0L, template, timeUp)
        );
        assertEquals(
                "Hết thời gian, quay lại nhận kết quả",
                TestTimeService.buildNotificationText(-1_000L, template, timeUp)
        );
    }
}
