package com.doan.studyy.core.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.TimeZone;

/**
 * Kiem tra parser ISO-8601 cua Study Service.
 *
 * <p>Backend tra {@code Instant.toString()}, tuc la co the co 9 chu so le giay
 * ({@code 2026-11-09T07:14:41.910061175Z}). {@code java.time} khong dung duoc
 * vi {@code minSdk} 24, nen parser nay phai tu xu ly phan le.
 */
public class IsoTimeTest {

    @Test
    public void parsesInstantWithNanoseconds() {
        Long millis = IsoTime.parseMillis("2026-11-09T07:14:41.910061175Z");

        assertEquals(Long.valueOf(1_794_208_481_910L), millis);
    }

    @Test
    public void parsesInstantWithoutFraction() {
        assertEquals(Long.valueOf(1_794_208_481_000L),
                IsoTime.parseMillis("2026-11-09T07:14:41Z"));
    }

    @Test
    public void parsesOneDigitFractionAsHundredsOfMillis() {
        // "…41.5Z" la 500 ms, khong phai 5 ms.
        assertEquals(Long.valueOf(1_794_208_481_500L),
                IsoTime.parseMillis("2026-11-09T07:14:41.5Z"));
    }

    @Test
    public void parsesPositiveOffset() {
        // 14:14:41+07:00 = 07:14:41Z
        assertEquals(Long.valueOf(1_794_208_481_000L),
                IsoTime.parseMillis("2026-11-09T14:14:41+07:00"));
    }

    @Test
    public void parsesNegativeOffset() {
        // 02:14:41-05:00 = 07:14:41Z
        assertEquals(Long.valueOf(1_794_208_481_000L),
                IsoTime.parseMillis("2026-11-09T02:14:41-05:00"));
    }

    @Test
    public void parsesOffsetWithoutColon() {
        assertEquals(Long.valueOf(1_794_208_481_000L),
                IsoTime.parseMillis("2026-11-09T14:14:41+0700"));
    }

    @Test
    public void returnsNullForNullOrBlank() {
        assertNull(IsoTime.parseMillis(null));
        assertNull(IsoTime.parseMillis(""));
        assertNull(IsoTime.parseMillis("   "));
    }

    @Test
    public void returnsNullForGarbage() {
        assertNull(IsoTime.parseMillis("khong-phai-thoi-gian"));
        assertNull(IsoTime.parseMillis("2026-11-09"));
        assertNull(IsoTime.parseMillis("07:14:41Z"));
    }

    /**
     * Ket qua khong duoc phu thuoc mui gio may: neu parser dung gio he thong
     * thi cung mot chuoi se cho ra gia tri khac nhau tren may cua nguoi dung.
     */
    @Test
    public void resultIsIndependentOfDeviceTimeZone() {
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            long inVietnam = IsoTime.parseMillis("2026-11-09T07:14:41Z");

            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
            long inNewYork = IsoTime.parseMillis("2026-11-09T07:14:41Z");

            assertEquals(inVietnam, inNewYork);
            assertEquals(1_794_208_481_000L, inVietnam);
        } finally {
            TimeZone.setDefault(original);
        }
    }

    /**
     * Gia tri phai co y nghia khi doi nguoc: cong them 75 giay phai ra dung
     * moc, day la thu ma dong ho dem su dung.
     */
    @Test
    public void addingSecondsMovesClockForward() {
        long start = IsoTime.parseMillis("2026-11-09T07:14:41Z");
        long later = IsoTime.parseMillis("2026-11-09T07:16:41Z");

        assertEquals(120_000L, later - start);
        assertTrue(later > start);
    }
}
