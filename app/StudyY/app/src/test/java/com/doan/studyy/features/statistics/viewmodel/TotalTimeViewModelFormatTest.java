package com.doan.studyy.features.statistics.viewmodel;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Khóa cách hiện số giây trên màn "Tổng thời gian học".
 *
 * <p>Điểm dễ sai nhất: 0 giây. {@code DurationFormat.shortDuration(0)} trả
 * "duới 1 phút" — dùng cho đồng hồ đang chạy, nhưng sai ở đây: người dùng mới
 * chưa học gì mà thấy "duới 1 phút" sẽ tưởng mình đã học được một chút.
 */
public class TotalTimeViewModelFormatTest {

    @Test
    public void zeroSecondsShowsPlaceholder() {
        assertEquals("--", TotalTimeViewModel.format(0L));
    }

    @Test
    public void negativeSecondsShowsPlaceholder() {
        // Dữ liệu âm chỉ đến từ bug; hiện "--" còn hơn hiện số vô nghĩa.
        assertEquals("--", TotalTimeViewModel.format(-30L));
    }

    @Test
    public void underOneMinuteIsSpelledOut() {
        assertEquals("dưới 1 phút", TotalTimeViewModel.format(20L));
        assertEquals("dưới 1 phút", TotalTimeViewModel.format(59L));
    }

    @Test
    public void minutesOnlyWhenUnderAnHour() {
        assertEquals("1 phút", TotalTimeViewModel.format(60L));
        assertEquals("53 phút", TotalTimeViewModel.format(3180L));
        assertEquals("59 phút", TotalTimeViewModel.format(3599L));
    }

    @Test
    public void hoursAndMinutesWhenOverAnHour() {
        assertEquals("1 giờ 05 phút", TotalTimeViewModel.format(3900L));
        assertEquals("2 giờ 00 phút", TotalTimeViewModel.format(7200L));
        assertEquals("13 giờ 18 phút", TotalTimeViewModel.format(47_880L));
    }
}
