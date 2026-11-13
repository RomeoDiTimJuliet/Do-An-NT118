package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Thong ke thoi gian hoc, khop voi {@code StudyStatisticsResponse} cua backend.
 *
 * <h3>Vi sao khong tu tinh tu danh sach phien</h3>
 * <p>App khong co endpoint liet ke toan bo phien, va ke ca co thi cung khong
 * nen tu cong: mot phien bat dau 23:50 phai chia cho hai ngay theo mui gio
 * nguoi dung, con {@code totalActiveSeconds} chi la mot con so. Server da cat
 * san theo {@code zone} va tra ve dung nhung gi man hinh can.
 *
 * <h3>Don vi</h3>
 * <p>Moi truong {@code ...Seconds} la giay. Khong co truong nao la chuoi da
 * dinh dang — dinh dang la viec cua tang UI, va tieng Viet co dau khong nen di
 * qua JSON.
 */
public final class StudyStatistics {

    @SerializedName("todayTotalSeconds")
    private long todayTotalSeconds;

    @SerializedName("monthTotalSeconds")
    private long monthTotalSeconds;

    @SerializedName("monthElapsedDays")
    private int monthElapsedDays;

    @SerializedName("monthActiveDays")
    private int monthActiveDays;

    @SerializedName("todayFlashcardSeconds")
    private long todayFlashcardSeconds;

    @SerializedName("todayTestSeconds")
    private long todayTestSeconds;

    @SerializedName("todayGroupStudySeconds")
    private long todayGroupStudySeconds;

    @SerializedName("todayOutsideStudySeconds")
    private long todayOutsideStudySeconds;

    @SerializedName("monthFlashcardSeconds")
    private long monthFlashcardSeconds;

    @SerializedName("monthTestSeconds")
    private long monthTestSeconds;

    @SerializedName("monthGroupStudySeconds")
    private long monthGroupStudySeconds;

    @SerializedName("monthOutsideStudySeconds")
    private long monthOutsideStudySeconds;

    @SerializedName("zone")
    @Nullable
    private String zone;

    @SerializedName("serverTime")
    @Nullable
    private String serverTimeRaw;

    public long getTodayTotalSeconds() {
        return todayTotalSeconds;
    }

    public long getMonthTotalSeconds() {
        return monthTotalSeconds;
    }

    public int getMonthElapsedDays() {
        return monthElapsedDays;
    }

    public int getMonthActiveDays() {
        return monthActiveDays;
    }

    public long getTodayFlashcardSeconds() {
        return todayFlashcardSeconds;
    }

    public long getTodayTestSeconds() {
        return todayTestSeconds;
    }

    public long getTodayGroupStudySeconds() {
        return todayGroupStudySeconds;
    }

    public long getTodayOutsideStudySeconds() {
        return todayOutsideStudySeconds;
    }

    public long getMonthFlashcardSeconds() {
        return monthFlashcardSeconds;
    }

    public long getMonthTestSeconds() {
        return monthTestSeconds;
    }

    public long getMonthGroupStudySeconds() {
        return monthGroupStudySeconds;
    }

    public long getMonthOutsideStudySeconds() {
        return monthOutsideStudySeconds;
    }

    @Nullable
    public String getZone() {
        return zone;
    }

    /**
     * Trung binh giay hoc moi ngay trong thang.
     *
     * <p>Tinh o client thay vi doc them mot truong: server da tra ca tu so
     * ({@code monthTotalSeconds}) lan mau so ({@code monthElapsedDays}), nen
     * mot phep chia khong the lech. Khi chua troi qua ngay nao thi tra 0 de
     * tranh chia cho 0.
     */
    public long getDailyAverageSeconds() {
        if (monthElapsedDays <= 0) {
            return 0L;
        }
        return Math.round((double) monthTotalSeconds / monthElapsedDays);
    }

    /** True khi nguoi dung chua hoc gi trong thang — UI hien "chưa có dữ liệu". */
    public boolean isEmpty() {
        return monthTotalSeconds <= 0L;
    }

    @NonNull
    @Override
    public String toString() {
        return "StudyStatistics{today=" + todayTotalSeconds
                + "s, month=" + monthTotalSeconds
                + "s, days=" + monthElapsedDays + "}";
    }
}
