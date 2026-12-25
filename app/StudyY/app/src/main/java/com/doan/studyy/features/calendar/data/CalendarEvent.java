package com.doan.studyy.features.calendar.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Một sự kiện / mục tiêu trong lịch (module 6).
 *
 * <p>Lưu offline bằng {@link CalendarRepository} dưới dạng JSON (Gson), nên
 * trường phải đơn giản: kiểu nguyên thủy, String, enum và danh sách số nguyên.
 * Constructor rỗng để Gson tạo được đối tượng khi đọc lại.
 *
 * <p>Thời gian lưu bằng epoch milliseconds ({@code startMillis},
 * {@code endMillis}) để không phụ thuộc múi giờ khi ghi file; khi hiển thị mới
 * đổi sang {@link java.time.LocalDate} theo múi giờ của máy.
 */
public final class CalendarEvent {

    /** Kiểu lặp của sự kiện. */
    public enum Recurrence {
        /** Chỉ diễn ra đúng ngày bắt đầu. */
        NONE,
        /** Lặp mỗi ngày kể từ ngày bắt đầu. */
        DAILY,
        /**
         * Lặp hàng tuần vào các thứ trong {@link #weekdays}; danh sách rỗng thì
         * lặp theo đúng thứ của ngày bắt đầu (sự kiện cũ / lịch máy).
         */
        WEEKLY,
        /**
         * Lặp theo các ngày cụ thể người dùng chọn ({@link #customDates}); sự kiện
         * cũ không có ngày cụ thể thì lặp theo danh sách thứ ({@link #weekdays}).
         */
        CUSTOM
    }

    private String id;
    private String title;
    @Nullable
    private String note;
    private long startMillis;
    private long endMillis;
    /** Màu đánh dấu sự kiện; hiện tại chỉ dùng chỉ số bảng màu có sẵn. */
    private int colorKey;
    @Nullable
    private Recurrence recurrence;
    @Nullable
    private List<Integer> weekdays;
    /**
     * Các ngày cụ thể của kiểu {@code CUSTOM}, dạng ISO {@code yyyy-MM-dd}. Rỗng
     * (hoặc thiếu trong JSON cũ) thì {@code CUSTOM} lặp theo {@link #weekdays}.
     */
    @Nullable
    private List<String> customDates;
    /**
     * Ngày cuối cùng (tính cả ngày đó) sự kiện lặp còn diễn ra, dạng ISO
     * {@code yyyy-MM-dd}. Null = lặp không giới hạn (UNTIL/COUNT của lịch máy).
     */
    @Nullable
    private String repeatUntil;
    /** Id sự kiện trong CalendarProvider của thiết bị; null nếu chỉ tồn tại trong app. */
    @Nullable
    private String deviceEventId;
    /** True khi sự kiện được nhập từ lịch thiết bị (không tạo trong app). */
    private boolean fromDevice;
    /** True khi là sự kiện riêng tư/bảo mật trên máy: hiện trong app nhưng không lên server. */
    private boolean localOnly;

    /** Nhắc trước giờ bắt đầu bao nhiêu phút; null = không nhắc. Chỉ lưu trong app. */
    @Nullable
    private Integer reminderMinutes;

    public CalendarEvent() {
        this.id = UUID.randomUUID().toString();
        this.recurrence = Recurrence.NONE;
        this.weekdays = new ArrayList<>();
    }

    /** Tạo sự kiện mới với id ngẫu nhiên. */
    @NonNull
    public static CalendarEvent create(
            @NonNull String title,
            @Nullable String note,
            long startMillis,
            long endMillis
    ) {
        CalendarEvent event = new CalendarEvent();
        event.setTitle(title);
        event.setNote(note);
        event.setStartMillis(startMillis);
        event.setEndMillis(endMillis);
        return event;
    }

    /**
     * Bản sao giữ nguyên id.
     *
     * <p>Dùng khi trả về "bản sao" của một sự kiện lặp rơi vào một ngày khác
     * ngày bắt đầu: màn hình hiển thị cần đúng giờ của ngày đó, nhưng khi người
     * dùng bấm vào vẫn phải mở đúng sự kiện gốc (xem
     * {@link CalendarRepository#getForDay}).
     */
    @NonNull
    public CalendarEvent duplicate() {
        CalendarEvent copy = new CalendarEvent();
        copy.id = id;
        copy.title = title;
        copy.note = note;
        copy.startMillis = startMillis;
        copy.endMillis = endMillis;
        copy.colorKey = colorKey;
        copy.recurrence = getRecurrence();
        copy.weekdays = new ArrayList<>(getWeekdays());
        copy.customDates = customDates == null ? null : new ArrayList<>(customDates);
        copy.repeatUntil = repeatUntil;
        copy.deviceEventId = deviceEventId;
        copy.fromDevice = fromDevice;
        copy.localOnly = localOnly;
        copy.reminderMinutes = reminderMinutes;
        return copy;
    }

    @Nullable
    public Integer getReminderMinutes() {
        return reminderMinutes;
    }

    public void setReminderMinutes(@Nullable Integer reminderMinutes) {
        this.reminderMinutes = reminderMinutes == null || reminderMinutes < 0 ? null : reminderMinutes;
    }

    public boolean isLocalOnly() {
        return localOnly;
    }

    public void setLocalOnly(boolean localOnly) {
        this.localOnly = localOnly;
    }

    @Nullable
    public String getDeviceEventId() {
        return deviceEventId;
    }

    public void setDeviceEventId(@Nullable String deviceEventId) {
        this.deviceEventId = deviceEventId;
    }

    public boolean isFromDevice() {
        return fromDevice;
    }

    public void setFromDevice(boolean fromDevice) {
        this.fromDevice = fromDevice;
    }

    @NonNull
    public String getId() {
        return id == null ? "" : id;
    }

    public void setId(@Nullable String id) {
        this.id = id;
    }

    @NonNull
    public String getTitle() {
        return title == null ? "" : title;
    }

    public void setTitle(@Nullable String title) {
        this.title = title;
    }

    @Nullable
    public String getNote() {
        return note;
    }

    public void setNote(@Nullable String note) {
        this.note = note;
    }

    public long getStartMillis() {
        return startMillis;
    }

    public void setStartMillis(long startMillis) {
        this.startMillis = startMillis;
    }

    public long getEndMillis() {
        return endMillis;
    }

    public void setEndMillis(long endMillis) {
        this.endMillis = endMillis;
    }

    public int getColorKey() {
        return colorKey;
    }

    public void setColorKey(int colorKey) {
        this.colorKey = colorKey;
    }

    /** Không bao giờ null: giá trị thiếu trong JSON được coi là {@code NONE}. */
    @NonNull
    public Recurrence getRecurrence() {
        return recurrence == null ? Recurrence.NONE : recurrence;
    }

    public void setRecurrence(@Nullable Recurrence recurrence) {
        this.recurrence = recurrence == null ? Recurrence.NONE : recurrence;
    }

    /**
     * Các thứ được chọn cho kiểu {@code CUSTOM} (1 = thứ 2 ... 7 = chủ nhật).
     * Không bao giờ null; giá trị ngoài 1..7 bị bỏ qua.
     */
    @NonNull
    public List<Integer> getWeekdays() {
        List<Integer> normalized = new ArrayList<>();
        if (weekdays != null) {
            for (Integer day : weekdays) {
                if (day != null && day >= 1 && day <= 7 && !normalized.contains(day)) {
                    normalized.add(day);
                }
            }
        }
        return normalized;
    }

    public void setWeekdays(@Nullable List<Integer> weekdays) {
        this.weekdays = weekdays == null ? new ArrayList<>() : new ArrayList<>(weekdays);
    }

    /**
     * Các ngày cụ thể của kiểu {@code CUSTOM}, tăng dần, không trùng. Không bao
     * giờ null; giá trị không đọc được bị bỏ qua.
     */
    @NonNull
    public List<LocalDate> getCustomDates() {
        TreeSet<LocalDate> sorted = new TreeSet<>();
        if (customDates != null) {
            for (String text : customDates) {
                if (text == null) {
                    continue;
                }
                try {
                    sorted.add(LocalDate.parse(text));
                } catch (DateTimeParseException e) {
                    // Dữ liệu hỏng/sửa tay: bỏ qua ngày đó.
                }
            }
        }
        return new ArrayList<>(sorted);
    }

    public void setCustomDates(@Nullable Collection<LocalDate> dates) {
        if (dates == null || dates.isEmpty()) {
            this.customDates = new ArrayList<>();
            return;
        }
        List<String> texts = new ArrayList<>();
        for (LocalDate date : new TreeSet<>(dates)) {
            texts.add(date.toString());
        }
        this.customDates = texts;
    }

    /** Ngày cuối cùng của chuỗi lặp (gồm cả ngày đó); null nếu lặp mãi mãi. */
    @Nullable
    public LocalDate getRepeatUntil() {
        if (repeatUntil == null) {
            return null;
        }
        try {
            return LocalDate.parse(repeatUntil);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public void setRepeatUntil(@Nullable LocalDate date) {
        this.repeatUntil = date == null ? null : date.toString();
    }

    public boolean isRecurring() {
        return getRecurrence() != Recurrence.NONE;
    }
}