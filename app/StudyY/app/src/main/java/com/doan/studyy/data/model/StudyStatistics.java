package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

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

    @SerializedName("month")
    @Nullable
    private String month;

    @SerializedName("monthHourSeconds")
    @Nullable
    private List<Long> monthHourSeconds;

    @SerializedName("last7DaysSeconds")
    @Nullable
    private List<Long> last7DaysSeconds;

    @SerializedName("zone")
    @Nullable
    private String zone;

    @SerializedName("date")
    @Nullable
    private String date;

    @SerializedName("dayTotalSeconds")
    private long dayTotalSeconds;

    @SerializedName("dayFlashcardSeconds")
    private long dayFlashcardSeconds;

    @SerializedName("dayTestSeconds")
    private long dayTestSeconds;

    @SerializedName("dayGroupStudySeconds")
    private long dayGroupStudySeconds;

    @SerializedName("dayOutsideStudySeconds")
    private long dayOutsideStudySeconds;

    @SerializedName("dayHourSeconds")
    @Nullable
    private List<Long> dayHourSeconds;

    @SerializedName("weekStart")
    @Nullable
    private String weekStart;

    @SerializedName("weekDaySeconds")
    @Nullable
    private List<Long> weekDaySeconds;

    @SerializedName("weekTotalSeconds")
    private long weekTotalSeconds;

    @SerializedName("weekElapsedDays")
    private int weekElapsedDays;

    /** Ngày được thống kê (yyyy-MM-dd). */
    @Nullable
    public String getDate() {
        return date;
    }

    public long getDayTotalSeconds() {
        return dayTotalSeconds;
    }

    public long getDayFlashcardSeconds() {
        return dayFlashcardSeconds;
    }

    public long getDayTestSeconds() {
        return dayTestSeconds;
    }

    public long getDayGroupStudySeconds() {
        return dayGroupStudySeconds;
    }

    public long getDayOutsideStudySeconds() {
        return dayOutsideStudySeconds;
    }

    /** 24 phần tử: giây học của ngày được chọn rơi vào từng giờ 0..23. */
    @NonNull
    public long[] getDayHourSeconds() {
        return toArray(dayHourSeconds, 24);
    }

    /** Thứ Hai của tuần chứa ngày được chọn (yyyy-MM-dd). */
    @Nullable
    public String getWeekStart() {
        return weekStart;
    }

    /** 7 phần tử T2..CN: giây học mỗi ngày của tuần được chọn. */
    @NonNull
    public long[] getWeekDaySeconds() {
        return toArray(weekDaySeconds, 7);
    }

    public long getWeekTotalSeconds() {
        return weekTotalSeconds;
    }

    /** Số ngày của tuần đã trôi qua tính đến hết hôm nay: tuần cũ 7, tuần tương lai 0. */
    public int getWeekElapsedDays() {
        return weekElapsedDays;
    }

    /** Trung bình giây mỗi ngày của tuần, chia cho số ngày đã trôi qua (0 khi tuần chưa bắt đầu). */
    public long getWeekDailyAverageSeconds() {
        return weekElapsedDays <= 0 ? 0L : Math.round((double) weekTotalSeconds / weekElapsedDays);
    }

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

    /** Thang duoc thong ke, dang {@code yyyy-MM}. */
    @Nullable
    public String getMonth() {
        return month;
    }

    /** 24 phan tu: giay hoc trong thang rơi vao tung gio 0..23. Khong bao gio null. */
    @NonNull
    public long[] getMonthHourSeconds() {
        return toArray(monthHourSeconds, 24);
    }

    /** 7 phan tu: giay hoc moi ngay, tu 6 ngay truoc den hom nay. Khong bao gio null. */
    @NonNull
    public long[] getLast7DaysSeconds() {
        return toArray(last7DaysSeconds, 7);
    }

    /** Trung binh giay hoc moi ngay trong 7 ngay gan nhat. */
    public long getLast7DaysAverageSeconds() {
        long total = 0L;
        for (long value : getLast7DaysSeconds()) {
            total += value;
        }
        return Math.round(total / 7.0);
    }

    @NonNull
    private static long[] toArray(@Nullable List<Long> source, int size) {
        long[] out = new long[size];
        if (source != null) {
            for (int i = 0; i < size && i < source.size(); i++) {
                Long value = source.get(i);
                out[i] = value == null ? 0L : value;
            }
        }
        return out;
    }

    /**
     * Trung binh giay hoc moi ngay trong thang.
     *
     * <p>Tinh o client thay vi doc them mot truong: server da tra ca tu so
     * ({@code monthTotalSeconds}) lan mau so ({@code monthElapsedDays}), nen
     * mot phep chia khong the lech. Khi chua troi qua ngay nao thi tra 0 de
     * tranh chia cho 0.
     */
    public long getWeeklyAverageSeconds() {
        if (monthElapsedDays <= 0) {
            return 0L;
        }
        return Math.round(monthTotalSeconds * 7.0 / monthElapsedDays);
    }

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
