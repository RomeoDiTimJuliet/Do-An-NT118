package com.doan.studyy.features.statistics.viewmodel;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Khoa cach hien so giay tren man "Tong thoi gian hoc".
 *
 * <p>Diem de sai nhat: 0 giay. {@code DurationFormat.shortDuration(0)} tra
 * "duới 1 phút" — dung cho dong ho dang chay, nhung sai o day: nguoi dung moi
 * chua hoc gi ma thay "duới 1 phút" se tuong minh da hoc duoc mot chut.
 */
public class TotalTimeViewModelFormatTest {

    @Test
    public void zeroSecondsShowsPlaceholder() {
        assertEquals("--", TotalTimeViewModel.format(0L));
    }

    @Test
    public void negativeSecondsShowsPlaceholder() {
        // Du lieu am chi den tu bug; hien "--" con hon hien so vo nghia.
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
