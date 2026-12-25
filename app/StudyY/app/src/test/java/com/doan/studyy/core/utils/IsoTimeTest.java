package com.doan.studyy.core.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.TimeZone;

/**
 * Kiểm tra parser ISO-8601 của Study Service.
 *
 * <p>Backend trả {@code Instant.toString()}, tức là có thể có 9 chữ số lẻ giây
 * ({@code 2026-11-09T07:14:41.910061175Z}). {@code java.time} không dùng được
 * vì {@code minSdk} 24, nên parser này phải tự xử lý phần lẻ.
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
        // "…41.5Z" là 500 ms, không phải 5 ms.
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
     * Kết quả không được phụ thuộc múi giờ máy: nếu parser dùng giờ hệ thống
     * thì cùng một chuỗi sẽ cho ra giá trị khác nhau trên máy của người dùng.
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
     * Giá trị phải có ý nghĩa khi đổi ngược: cộng thêm 75 giây phải ra đúng
     * mốc, đây là thứ mà đồng hồ đếm sử dụng.
     */
    @Test
    public void addingSecondsMovesClockForward() {
        long start = IsoTime.parseMillis("2026-11-09T07:14:41Z");
        long later = IsoTime.parseMillis("2026-11-09T07:16:41Z");

        assertEquals(120_000L, later - start);
        assertTrue(later > start);
    }
}
