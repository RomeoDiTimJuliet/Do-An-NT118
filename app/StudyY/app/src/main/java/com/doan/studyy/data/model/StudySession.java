package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;
import com.doan.studyy.core.utils.IsoTime;

/**
 * Trang thai mot phien hoc, khop voi {@code StudySessionResponse} cua backend.
 *
 * <h3>Server la nguon su that ve thoi gian</h3>
 *
 * {@link #getTotalActiveSeconds()} la tong giay hoc **da bao gom** segment dang
 * mo, do server tinh. App khong duoc tu cong {@code now - startedAt} bang dong
 * ho dien thoai, vi chi can chinh gio may la so lieu sai.
 *
 * <p>Cach hien thi dung:
 * <pre>
 *   hienThi = totalActiveSeconds + (now - serverTime)
 * </pre>
 * {@code now - serverTime} chi de tick giua hai lan goi API, va phai duoc dat
 * lai moi khi co response moi (heartbeat hoac {@code /active}).
 *
 * <p>Lop nay giu ca moc ISO goc lan gia tri epoch da parse, de tang UI khong
 * phai parse lai moi giay.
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

    // ------------------------------------------------------------- parse mot lan

    /** Moc server tra ve, epoch millis; 0 neu backend khong gui. */
    public long getServerTimeMillis() {
        Long parsed = IsoTime.parseMillis(serverTimeRaw);
        return parsed == null ? 0L : parsed;
    }

    public long getStartedAtMillis() {
        Long parsed = IsoTime.parseMillis(startedAtRaw);
        return parsed == null ? 0L : parsed;
    }

    /** 0 khi phien chua ket thuc. */
    public long getEndedAtMillis() {
        Long parsed = IsoTime.parseMillis(endedAtRaw);
        return parsed == null ? 0L : parsed;
    }

    /** 0 khi khong o trang thai {@code STUDYING}. */
    public long getCurrentSegmentStartedAtMillis() {
        Long parsed = IsoTime.parseMillis(currentSegmentStartedAtRaw);
        return parsed == null ? 0L : parsed;
    }

    /** 0 khi client chua gui heartbeat lan nao. */
    public long getLastHeartbeatAtMillis() {
        Long parsed = IsoTime.parseMillis(lastHeartbeatAtRaw);
        return parsed == null ? 0L : parsed;
    }

    // ------------------------------------------------------------------ truy cap

    /** Khoa cua phien; 0 neu backend khong gui (khong nen xay ra). */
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

    /** Tong giay hoc hieu luc, DA bao gom segment dang mo. */
    public long getTotalActiveSeconds() {
        return totalActiveSeconds == null ? 0L : totalActiveSeconds;
    }

    /** So giay cua segment dang mo; 0 khi khong hoc. */
    public long getCurrentSegmentSeconds() {
        return currentSegmentSeconds == null ? 0L : currentSegmentSeconds;
    }

    /**
     * Dong ho can hien thi **ngay luc nhan response**.
     *
     * <p>Chi la moc bat dau cho phan tick: UI cong them thoi gian troi qua ke
     * tu {@code serverTime}. Khong dung dong ho may de tinh tong.
     */
    public long getTotalActiveSecondsAtServerTime() {
        return getTotalActiveSeconds();
    }

    @Nullable
    public StudyClosedReason getClosedReason() {
        return closedReason;
    }

    /** True khi phien da ket thuc (COMPLETED/CANCELLED). */
    public boolean isFinished() {
        return !getStatus().isOpen();
    }

    /** True khi dang thuc su tinh gio. */
    public boolean isCounting() {
        return getStatus().isCounting();
    }

    /**
     * True khi phien bi dong boi job quet vi app da chet.
     *
     * <p>UI dung co nay de hien thong bao "phien da tu dong ket thuc" thay vi
     * im lang dua nguoi dung ve man hinh chinh.
     */
    public boolean isClosedAsStale() {
        return closedReason == StudyClosedReason.STALE;
    }

    /**
     * So giay hoc tai thoi diem {@code nowMillis}, tinh tu moc {@code serverTime}.
     *
     * <p>Chi cong phan troi qua khi phien dang {@code STUDYING}: phien
     * {@code PAUSED} hoac {@code WAITING} phai dung yen.
     */
    public long projectSecondsAt(long nowMillis) {
        long base = getTotalActiveSeconds();
        if (!isCounting()) {
            return base;
        }
        long serverMillis = getServerTimeMillis();
        if (serverMillis <= 0L) {
            // Backend khong tra serverTime: khong the tick an toan, dung so goc.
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
