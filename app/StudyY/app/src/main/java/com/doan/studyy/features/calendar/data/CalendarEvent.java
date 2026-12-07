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
 * Mot su kien / muc tieu trong lich (module 6).
 *
 * <p>Luu offline bang {@link CalendarRepository} duoi dang JSON (Gson), nen
 * truong phai don gian: kieu nguyen thuy, String, enum va danh sach so nguyen.
 * Constructor rong de Gson tao duoc doi tuong khi doc lai.
 *
 * <p>Thoi gian luu bang epoch milliseconds ({@code startMillis},
 * {@code endMillis}) de khong phu thuoc mui gio khi ghi file; khi hien thi moi
 * doi sang {@link java.time.LocalDate} theo mui gio cua may.
 */
public final class CalendarEvent {

    /** Kieu lap cua su kien. */
    public enum Recurrence {
        /** Chi dien ra dung ngay bat dau. */
        NONE,
        /** Lap moi ngay ke tu ngay bat dau. */
        DAILY,
        /**
         * Lap hang tuan vao cac thu trong {@link #weekdays}; danh sach rong thi
         * lap theo dung thu cua ngay bat dau (su kien cu / lich may).
         */
        WEEKLY,
        /**
         * Lap theo cac ngay cu the nguoi dung chon ({@link #customDates}); su kien
         * cu khong co ngay cu the thi lap theo danh sach thu ({@link #weekdays}).
         */
        CUSTOM
    }

    private String id;
    private String title;
    @Nullable
    private String note;
    private long startMillis;
    private long endMillis;
    /** Mau danh dau su kien; hien tai chi dung chi so bang mau co san. */
    private int colorKey;
    @Nullable
    private Recurrence recurrence;
    @Nullable
    private List<Integer> weekdays;
    /**
     * Cac ngay cu the cua kieu {@code CUSTOM}, dang ISO {@code yyyy-MM-dd}. Rong
     * (hoac thieu trong JSON cu) thi {@code CUSTOM} lap theo {@link #weekdays}.
     */
    @Nullable
    private List<String> customDates;
    /**
     * Ngay cuoi cung (tinh ca ngay do) su kien lap con dien ra, dang ISO
     * {@code yyyy-MM-dd}. Null = lap khong gioi han (UNTIL/COUNT cua lich may).
     */
    @Nullable
    private String repeatUntil;
    /** Id su kien trong CalendarProvider cua thiet bi; null neu chi ton tai trong app. */
    @Nullable
    private String deviceEventId;
    /** True khi su kien duoc nhap tu lich thiet bi (khong tao trong app). */
    private boolean fromDevice;
    /** True khi la su kien rieng tu/bao mat tren may: hien trong app nhung khong len server. */
    private boolean localOnly;

    /** Nhắc trước giờ bắt đầu bao nhiêu phút; null = không nhắc. Chỉ lưu trong app. */
    @Nullable
    private Integer reminderMinutes;

    public CalendarEvent() {
        this.id = UUID.randomUUID().toString();
        this.recurrence = Recurrence.NONE;
        this.weekdays = new ArrayList<>();
    }

    /** Tao su kien moi voi id ngau nhien. */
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
     * Ban sao giu nguyen id.
     *
     * <p>Dung khi tra ve "ban sao" cua mot su kien lap roi vao mot ngay khac
     * ngay bat dau: man hinh hien thi can dung gio cua ngay do, nhung khi nguoi
     * dung bam vao van phai mo dung su kien goc (xem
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

    /** Khong bao gio null: gia tri thieu trong JSON duoc coi la {@code NONE}. */
    @NonNull
    public Recurrence getRecurrence() {
        return recurrence == null ? Recurrence.NONE : recurrence;
    }

    public void setRecurrence(@Nullable Recurrence recurrence) {
        this.recurrence = recurrence == null ? Recurrence.NONE : recurrence;
    }

    /**
     * Cac thu duoc chon cho kieu {@code CUSTOM} (1 = thu 2 ... 7 = chu nhat).
     * Khong bao gio null; gia tri ngoai 1..7 bi bo qua.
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
     * Cac ngay cu the cua kieu {@code CUSTOM}, tang dan, khong trung. Khong bao
     * gio null; gia tri khong doc duoc bi bo qua.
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
                    // Du lieu hong/sua tay: bo qua ngay do.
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

    /** Ngay cuoi cung cua chuoi lap (gom ca ngay do); null neu lap mai mai. */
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