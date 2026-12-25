package com.studyy.study.dto;

import com.studyy.study.enums.StudyActivityType;
import com.studyy.study.enums.StudyClosedReason;
import com.studyy.study.enums.StudySessionStatus;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class StudySessionDTO {

    private StudySessionDTO() {}

    public record StartStudySessionRequest(

            @NotNull(message = "Loại hoạt động học không được để trống")
            StudyActivityType activityType

    ) {
    }

    public record EndActiveSessionRequest(

            @NotNull(message = "userId không được để trống")
            Long userId

    ) {
    }

    /**
     * Trang thai mot phien hoc.
     *
     * <p>Quy uoc quan trong: {@code totalActiveSeconds} la tong thoi gian hoc
     * <b>da bao gom</b> segment dang mo, do SERVER tinh. Client khong duoc tu
     * cong them {@code now - currentSegmentStartedAt} bang dong ho dien thoai,
     * vi nhu vay chi can chinh gio may la so lieu sai.
     *
     * <p>Client chi can:
     * <pre>
     *   hienThi = totalActiveSeconds + (now - serverTime)   // dong ho may chi de tick
     * </pre>
     * va dinh ky goi lai API (hoac heartbeat) de dong bo lai moc {@code serverTime}.
     */
    public record StudySessionResponse(

            Long sessionId,

            StudyActivityType activityType,

            StudySessionStatus status,

            Instant startedAt,

            Instant endedAt,

            /** Tong giay hoc hieu luc, DA bao gom segment dang mo. */
            Long totalActiveSeconds,

            /** So giay cua segment dang mo (0 neu khong hoc). */
            Long currentSegmentSeconds,

            /** Moc bat dau segment dang mo, null neu khong o trang thai STUDYING. */
            Instant currentSegmentStartedAt,

            /** Gio phia server tai thoi diem tra response — dung lam moc cho client. */
            Instant serverTime,

            /** Lan heartbeat cuoi cung, null neu client chua gui. */
            Instant lastHeartbeatAt,

            /** Duong nao da dong phien, null khi phien con hieu luc. */
            StudyClosedReason closedReason
    ) {
    }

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
}
