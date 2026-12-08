package com.studyy.study.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Thong ke thoi gian hoc cua mot nguoi dung, da cat moc ngay / gio theo mui
 * gio cua ho.
 *
 * <p>Moi truong {@code ...Seconds} la giay. {@code today*} luon la ngay hien
 * tai cua {@code zone}; {@code month*} la thang duoc hoi ({@code month}).
 */
public record StudyStatisticsResponse(

        /** Thang duoc thong ke, dang {@code yyyy-MM}. */
        String month,

        /** Ngay hom nay theo {@code zone}. */
        LocalDate today,

        long todayTotalSeconds,
        long todayFlashcardSeconds,
        long todayTestSeconds,
        long todayGroupStudySeconds,
        long todayOutsideStudySeconds,

        long monthTotalSeconds,
        long monthFlashcardSeconds,
        long monthTestSeconds,
        long monthGroupStudySeconds,
        long monthOutsideStudySeconds,

        /** So ngay da troi qua cua thang (thang hien tai: den het hom nay). */
        int monthElapsedDays,

        /** So ngay trong thang co hoc it nhat mot giay. */
        int monthActiveDays,

        /** 24 phan tu: tong giay hoc trong thang rơi vao tung gio 0..23. */
        List<Long> monthHourSeconds,

        /** 7 phan tu: tong giay moi ngay, tu 6 ngay truoc den hom nay. */
        List<Long> last7DaysSeconds,

        String zone,

        Instant serverTime,

        /** Ngay duoc hoi ({@code date}); mac dinh hom nay theo {@code zone}. */
        LocalDate date,

        long dayTotalSeconds,
        long dayFlashcardSeconds,
        long dayTestSeconds,
        long dayGroupStudySeconds,
        long dayOutsideStudySeconds,

        /** 24 phan tu: giay hoc cua {@code date} roi vao tung gio 0..23. */
        List<Long> dayHourSeconds,

        /** Thu Hai cua tuan chua {@code date}. */
        LocalDate weekStart,

        /** 7 phan tu T2..CN: giay hoc moi ngay cua tuan chua {@code date}. */
        List<Long> weekDaySeconds,

        long weekTotalSeconds,

        /** So ngay cua tuan da troi qua den het hom nay: tuan cu 7, tuan tuong lai 0. */
        int weekElapsedDays
) {
}
