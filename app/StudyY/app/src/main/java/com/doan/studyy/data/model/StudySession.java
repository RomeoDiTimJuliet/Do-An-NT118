package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;
import com.doan.studyy.core.utils.IsoTime;

/**
 * Trạng thái một phiên học, khớp với {@code StudySessionResponse} của backend.
 *
 * <h3>Server là nguồn sự thật về thời gian</h3>
 *
 * {@link #getTotalActiveSeconds()} là tổng giây học **đã bao gồm** segment đang
 * mở, do server tính. App không được tự cộng {@code now - startedAt} bằng đồng
 * hồ điện thoại, vì chỉ cần chỉnh giờ máy là số liệu sai.
 *
 * <p>Cách hiển thị đúng:
 * <pre>
 *   hienThi = totalActiveSeconds + (now - serverTime)
 * </pre>
 * {@code now - serverTime} chỉ để tick giữa hai lần gọi API, và phải được đặt
 * lại mỗi khi có response mới (heartbeat hoặc {@code /active}).
 *
 * <p>Lớp này giữ cả mốc ISO gốc lẫn giá trị epoch đã parse, để tầng UI không
 * phải parse lại mỗi giây.
 */
public final class StudySession {

    @SerializedName("sessionId")
    @Nullable
    private Long sessionId;

    @SerializedName("activityType")
    @Nullable
    private StudyActivityType activityType;

    @SerializedName("status")
    @Nullable
    private StudySessionStatus status;

    @SerializedName("startedAt")
    @Nullable
    private String startedAtRaw;

    @SerializedName("endedAt")
    @Nullable
    private String endedAtRaw;

    @SerializedName("totalActiveSeconds")
    @Nullable
    private Long totalActiveSeconds;

    @SerializedName("currentSegmentSeconds")
    @Nullable
    private Long currentSegmentSeconds;

    @SerializedName("currentSegmentStartedAt")
    @Nullable
    private String currentSegmentStartedAtRaw;

    @SerializedName("serverTime")
    @Nullable
    private String serverTimeRaw;

    @SerializedName("lastHeartbeatAt")
    @Nullable
    private String lastHeartbeatAtRaw;

    @SerializedName("closedReason")
    @Nullable
    private StudyClosedReason closedReason;

    // ------------------------------------------------------------- parse một lần

    /** Mốc server trả về, epoch millis; 0 nếu backend không gửi. */
    public long getServerTimeMillis() {
        Long parsed = IsoTime.parseMillis(serverTimeRaw);
        return parsed == null ? 0L : parsed;
    }

    public long getStartedAtMillis() {
        Long parsed = IsoTime.parseMillis(startedAtRaw);
        return parsed == null ? 0L : parsed;
    }

    /** 0 khi phiên chưa kết thúc. */
    public long getEndedAtMillis() {
        Long parsed = IsoTime.parseMillis(endedAtRaw);
        return parsed == null ? 0L : parsed;
    }

    /** 0 khi không ở trạng thái {@code STUDYING}. */
    public long getCurrentSegmentStartedAtMillis() {
        Long parsed = IsoTime.parseMillis(currentSegmentStartedAtRaw);
        return parsed == null ? 0L : parsed;
    }

    /** 0 khi client chưa gửi heartbeat lần nào. */
    public long getLastHeartbeatAtMillis() {
        Long parsed = IsoTime.parseMillis(lastHeartbeatAtRaw);
        return parsed == null ? 0L : parsed;
    }

    // ------------------------------------------------------------------ truy cập

    /** Khóa của phiên; 0 nếu backend không gửi (không nên xảy ra). */
    public long getSessionId() {
        return sessionId == null ? 0L : sessionId;
    }

    @NonNull
    public StudyActivityType getActivityType() {
        return activityType == null ? StudyActivityType.OUTSIDE_STUDY : activityType;
    }

    @NonNull
    public StudySessionStatus getStatus() {
        return status == null ? StudySessionStatus.COMPLETED : status;
    }

    /** Tổng giây học hiệu lực, ĐÃ bao gồm segment đang mở. */
    public long getTotalActiveSeconds() {
        return totalActiveSeconds == null ? 0L : totalActiveSeconds;
    }

    /** Số giây của segment đang mở; 0 khi không học. */
    public long getCurrentSegmentSeconds() {
        return currentSegmentSeconds == null ? 0L : currentSegmentSeconds;
    }

    /**
     * Đồng hồ cần hiển thị **ngay lúc nhận response**.
     *
     * <p>Chỉ là mốc bắt đầu cho phần tick: UI cộng thêm thời gian trôi qua kể
     * từ {@code serverTime}. Không dùng đồng hồ máy để tính tổng.
     */
    public long getTotalActiveSecondsAtServerTime() {
        return getTotalActiveSeconds();
    }

    @Nullable
    public StudyClosedReason getClosedReason() {
        return closedReason;
    }

    /** True khi phiên đã kết thúc (COMPLETED/CANCELLED). */
    public boolean isFinished() {
        return !getStatus().isOpen();
    }

    /** True khi đang thực sự tính giờ. */
    public boolean isCounting() {
        return getStatus().isCounting();
    }

    /**
     * True khi phiên bị đóng bởi job quét vì app đã chết.
     *
     * <p>UI dùng cờ này để hiện thông báo "phiên đã tự động kết thúc" thay vì
     * im lặng đưa người dùng về màn hình chính.
     */
    public boolean isClosedAsStale() {
        return closedReason == StudyClosedReason.STALE;
    }

    /**
     * Số giây học tại thời điểm {@code nowMillis}, tính từ mốc {@code serverTime}.
     *
     * <p>Chỉ cộng phần trôi qua khi phiên đang {@code STUDYING}: phiên
     * {@code PAUSED} hoặc {@code WAITING} phải đứng yên.
     */
    public long projectSecondsAt(long nowMillis) {
        long base = getTotalActiveSeconds();
        if (!isCounting()) {
            return base;
        }
        long serverMillis = getServerTimeMillis();
        if (serverMillis <= 0L) {
            // Backend không trả serverTime: không thể tick an toàn, dùng số gốc.
            return base;
        }
        long driftMillis = nowMillis - serverMillis;
        if (driftMillis <= 0L) {
            return base;
        }
        return base + driftMillis / 1000L;
    }

    @NonNull
    @Override
    public String toString() {
        return "StudySession{id=" + getSessionId()
                + ", activity=" + getActivityType()
                + ", status=" + getStatus()
                + ", totalActiveSeconds=" + getTotalActiveSeconds()
                + ", currentSegmentSeconds=" + getCurrentSegmentSeconds()
                + ", closedReason=" + closedReason
                + '}';
    }
}
