package com.doan.studyy.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.network.GsonFactory;

import org.junit.Test;

/**
 * Kiểm tra {@link StudySession}: map JSON và quy tắc tính giờ.
 *
 * <p>Quy tắc quan trọng nhất: {@code totalActiveSeconds} là số server tính,
 * bao gồm cả segment đang mở. Client chỉ được cộng phần trôi qua kể từ
 * {@code serverTime} để đồng hồ tick, và chỉ khi đang {@code STUDYING}.
 */
public class StudySessionTest {

    private static StudySession parse(String json) {
        return GsonFactory.get().fromJson(json, StudySession.class);
    }

    // ------------------------------------------------------------------- map

    @Test
    public void readsFullResponse() {
        StudySession session = parse("{\"sessionId\":41,"
                + "\"activityType\":\"OUTSIDE_STUDY\",\"status\":\"STUDYING\","
                + "\"startedAt\":\"2026-11-09T07:00:00Z\",\"endedAt\":null,"
                + "\"totalActiveSeconds\":900,\"currentSegmentSeconds\":120,"
                + "\"currentSegmentStartedAt\":\"2026-11-09T07:13:00Z\","
                + "\"serverTime\":\"2026-11-09T07:15:00Z\","
                + "\"lastHeartbeatAt\":\"2026-11-09T07:14:30Z\","
                + "\"closedReason\":null}");

        assertEquals(41L, session.getSessionId());
        assertEquals(StudyActivityType.OUTSIDE_STUDY, session.getActivityType());
        assertEquals(StudySessionStatus.STUDYING, session.getStatus());
        assertEquals(900L, session.getTotalActiveSeconds());
        assertEquals(120L, session.getCurrentSegmentSeconds());
        assertNull(session.getClosedReason());
        assertFalse(session.isFinished());
        assertTrue(session.isCounting());

        // Mốc thời gian được parse một lần sang epoch millis.
        assertEquals(1_794_207_600_000L, session.getStartedAtMillis());
        assertEquals(1_794_208_500_000L, session.getServerTimeMillis());
        assertEquals(0L, session.getEndedAtMillis());
    }

    @Test
    public void defaultsAreSafeWhenServerOmitsFields() {
        StudySession session = parse("{}");

        assertEquals(0L, session.getSessionId());
        assertEquals(0L, session.getTotalActiveSeconds());
        assertEquals(0L, session.getServerTimeMillis());
        assertEquals(StudyActivityType.OUTSIDE_STUDY, session.getActivityType());
        // Trạng thái mặc định là kết thúc, để UI không vô tình hiện đồng hồ chạy.
        assertEquals(StudySessionStatus.COMPLETED, session.getStatus());
        assertTrue(session.isFinished());
    }

    @Test
    public void completedSessionIsNotCounting() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"COMPLETED\","
                + "\"totalActiveSeconds\":1800,\"closedReason\":\"MANUAL\"}");

        assertTrue(session.isFinished());
        assertFalse(session.isCounting());
        assertEquals(StudyClosedReason.MANUAL, session.getClosedReason());
        assertFalse(session.isClosedAsStale());
    }

    @Test
    public void staleSessionIsDetected() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"COMPLETED\","
                + "\"totalActiveSeconds\":300,\"closedReason\":\"STALE\"}");

        assertTrue(session.isClosedAsStale());
    }

    @Test
    public void waitingSessionIsOpenButNotCounting() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"WAITING\","
                + "\"totalActiveSeconds\":0}");

        assertTrue(session.getStatus().isOpen());
        assertFalse(session.isFinished());
        assertFalse(session.isCounting());
    }

    // ---------------------------------------------------------- tính thời gian

    /**
     * Khi đang STUDYING, đồng hồ phải tick theo {@code serverTime} chứ không
     * theo {@code startedAt}: server mới là nguồn sự thật.
     */
    @Test
    public void projectsSecondsForwardOnlyWhileStudying() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"STUDYING\","
                + "\"totalActiveSeconds\":900,"
                + "\"serverTime\":\"2026-11-09T07:15:00Z\"}");

        long serverMillis = session.getServerTimeMillis();

        assertEquals("Ngay lúc nhận response", 900L, session.projectSecondsAt(serverMillis));
        assertEquals("Sau 30 giây", 930L, session.projectSecondsAt(serverMillis + 30_000L));
        assertEquals("Sau 5 phút", 1200L, session.projectSecondsAt(serverMillis + 300_000L));
    }

    @Test
    public void doesNotProjectWhenPaused() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"PAUSED\","
                + "\"totalActiveSeconds\":900,"
                + "\"serverTime\":\"2026-11-09T07:15:00Z\"}");

        long serverMillis = session.getServerTimeMillis();

        assertEquals("Tạm dừng thì đồng hồ phải đứng yên",
                900L, session.projectSecondsAt(serverMillis + 600_000L));
    }

    @Test
    public void doesNotProjectWhenWaiting() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"WAITING\","
                + "\"totalActiveSeconds\":0,"
                + "\"serverTime\":\"2026-11-09T07:15:00Z\"}");

        assertEquals(0L, session.projectSecondsAt(session.getServerTimeMillis() + 60_000L));
    }

    /**
     * Nếu đồng hồ máy chạy chậm hơn server (drift âm), không được trừ bớt giờ
     * học — chỉ bỏ qua phần tick.
     */
    @Test
    public void clockBehindServerDoesNotSubtractTime() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"STUDYING\","
                + "\"totalActiveSeconds\":900,"
                + "\"serverTime\":\"2026-11-09T07:15:00Z\"}");

        long serverMillis = session.getServerTimeMillis();

        assertEquals(900L, session.projectSecondsAt(serverMillis - 60_000L));
    }

    @Test
    public void missingServerTimeFallsBackToRawTotal() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"STUDYING\","
                + "\"totalActiveSeconds\":900}");

        // Không có mốc serverTime thì không thể tick an toàn, dùng số gốc.
        assertEquals(900L, session.projectSecondsAt(System.currentTimeMillis()));
    }

    @Test
    public void totalActiveSecondsAtServerTimeIsTheRawValue() {
        StudySession session = parse("{\"sessionId\":1,\"status\":\"STUDYING\","
                + "\"totalActiveSeconds\":900,"
                + "\"serverTime\":\"2026-11-09T07:15:00Z\"}");

        // Đây là mốc bắt đầu cho phần tick, không được cộng thêm gì.
        assertEquals(900L, session.getTotalActiveSecondsAtServerTime());
    }

    // -------------------------------------------------------------- enum guards

    @Test
    public void activityTypesMatchBackendNames() {
        // Tên enum được gửi thẳng trong body, nên đổi tên là đổi hợp đồng.
        assertEquals("OUTSIDE_STUDY", StudyActivityType.OUTSIDE_STUDY.name());
        assertEquals("FLASHCARD", StudyActivityType.FLASHCARD.name());
        assertEquals("TEST", StudyActivityType.TEST.name());
        assertEquals("GROUP_STUDY", StudyActivityType.GROUP_STUDY.name());
    }

    @Test
    public void sessionStatusOpenAndCountingFlags() {
        assertTrue(StudySessionStatus.WAITING.isOpen());
        assertTrue(StudySessionStatus.STUDYING.isOpen());
        assertTrue(StudySessionStatus.PAUSED.isOpen());
        assertFalse(StudySessionStatus.COMPLETED.isOpen());
        assertFalse(StudySessionStatus.CANCELLED.isOpen());

        assertTrue(StudySessionStatus.STUDYING.isCounting());
        assertFalse(StudySessionStatus.PAUSED.isCounting());
        assertFalse(StudySessionStatus.WAITING.isCounting());
    }

    @Test
    public void closedReasonsMatchBackendNames() {
        assertEquals("MANUAL", StudyClosedReason.MANUAL.name());
        assertEquals("LOGOUT", StudyClosedReason.LOGOUT.name());
        assertEquals("STALE", StudyClosedReason.STALE.name());
    }
}
