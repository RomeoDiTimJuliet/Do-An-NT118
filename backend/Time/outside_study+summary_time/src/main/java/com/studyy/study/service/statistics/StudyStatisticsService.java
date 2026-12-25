package com.studyy.study.service.statistics;

import com.studyy.study.dto.StudySessionDTO.StudyStatisticsResponse;
import com.studyy.study.entity.StudySession;
import com.studyy.study.entity.StudySessionSegment;
import com.studyy.study.repository.StudySessionSegmentRepository;
import com.studyy.study.service.StudyTimePolicy;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Thong ke thoi gian hoc tu cac segment that.
 *
 * <p>Segment da dong lay moc that cua no; segment dang mo duoc chot tai
 * {@link StudyTimePolicy#effectiveEnd} nhu cach tinh o phien hoc, nen so
 * lieu khong phong len khi app bi kill.
 */
@Service
public class StudyStatisticsService {

    private static final int RECENT_DAYS = 7;

    private final StudySessionSegmentRepository segmentRepository;
    private final StudyTimePolicy timePolicy;

    public StudyStatisticsService(
            StudySessionSegmentRepository segmentRepository,
            StudyTimePolicy timePolicy
    ) {
        this.segmentRepository = segmentRepository;
        this.timePolicy = timePolicy;
    }

    @Transactional(readOnly = true)
    public StudyStatisticsResponse statistics(
            Long userId,
            YearMonth month,
            ZoneId zone
    ) {
        return statistics(userId, month, zone, Instant.now());
    }

    @Transactional(readOnly = true)
    public StudyStatisticsResponse statistics(
            Long userId,
            YearMonth month,
            ZoneId zone,
            Instant now
    ) {
        return statistics(userId, month, zone, now, null);
    }

    @Transactional(readOnly = true)
    public StudyStatisticsResponse statistics(
            Long userId,
            YearMonth month,
            ZoneId zone,
            LocalDate date
    ) {
        return statistics(userId, month, zone, Instant.now(), date);
    }

    /** {@code date == null} nghia la hom nay. */
    @Transactional(readOnly = true)
    public StudyStatisticsResponse statistics(
            Long userId,
            YearMonth month,
            ZoneId zone,
            Instant now,
            LocalDate date
    ) {

        LocalDate today = now.atZone(zone).toLocalDate();
        LocalDate day = date == null ? today : date;
        LocalDate weekStart = day.with(
                java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));

        Instant monthFrom = month.atDay(1).atStartOfDay(zone).toInstant();
        Instant monthTo = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant();

        Instant recentFrom = today.minusDays(RECENT_DAYS - 1L)
                .atStartOfDay(zone).toInstant();
        Instant todayTo = today.plusDays(1).atStartOfDay(zone).toInstant();

        Instant weekFrom = weekStart.atStartOfDay(zone).toInstant();
        Instant weekTo = weekStart.plusDays(7).atStartOfDay(zone).toInstant();

        Instant from = earliest(monthFrom, recentFrom, weekFrom);
        Instant to = latest(monthTo, todayTo, weekTo);

        List<StudyStatisticsCalculator.Interval> intervals = new ArrayList<>();

        for (StudySessionSegment segment
                : segmentRepository.findOverlapping(userId, from, to)) {

            StudySession session = segment.getSession();

            Instant end = segment.getEndedAt() != null
                    ? segment.getEndedAt()
                    : timePolicy.effectiveEnd(
                            segment.getStartedAt(),
                            session.getLastHeartbeatAt(),
                            now
                    );

            if (end.isAfter(segment.getStartedAt())) {
                intervals.add(new StudyStatisticsCalculator.Interval(
                        segment.getStartedAt(),
                        end,
                        session.getActivityType()
                ));
            }
        }

        return StudyStatisticsCalculator.compute(intervals, month, now, zone, date);
    }

    private static Instant earliest(Instant a, Instant b, Instant c) {
        return a.isBefore(b) ? (a.isBefore(c) ? a : c) : (b.isBefore(c) ? b : c);
    }

    private static Instant latest(Instant a, Instant b, Instant c) {
        return a.isAfter(b) ? (a.isAfter(c) ? a : c) : (b.isAfter(c) ? b : c);
    }
}
