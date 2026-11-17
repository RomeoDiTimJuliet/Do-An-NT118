package com.doan.studyy.features.calendar.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Logic thuan cho su kien lap, khong phu thuoc Android / {@code SharedPreferences}.
 *
 * <p>Tach ra khoi {@link CalendarRepository} de unit test JVM chay duoc: phan
 * con lai cua repository chi doc/ghi JSON, con "su kien nay co roi vao ngay kia
 * khong" la ham thuan tinh o day.
 *
 * <p>Quy uoc thu: 1 = thu 2 ... 7 = chu nhat, khop voi
 * {@link DayOfWeek#getValue()} cua {@code java.time} (khac {@code Calendar} cu
 * co chu nhat = 1).
 */
public final class CalendarRecurrence {

    private CalendarRecurrence() {
        throw new AssertionError("Khong tao instance cho CalendarRecurrence");
    }

    /**
     * Ngay (theo mui gio he thong) cua mot moc epoch milliseconds.
     */
    @NonNull
    public static LocalDate dateOf(long millis) {
        return Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }

    /**
     * Ngay cua {@code millis} theo mot mui gio cu the (dung trong test).
     */
    @NonNull
    public static LocalDate dateOf(long millis, @NonNull ZoneId zone) {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate();
    }

    /**
     * Su kien co dien ra trong {@code day} khong.
     *
     * <p>Khong bao gio tra {@code true} cho ngay truoc ngay bat dau: nguoi dung
     * dat lich tu hom nay thi khong duoc thay no o cac ngay da qua.
     *
     * @param event       su kien goc (chi doc)
     * @param day         ngay dang xet
     * @param startDate   ngay bat dau cua su kien (theo cung mui gio voi {@code day})
     */
    public static boolean occursOn(
            @NonNull CalendarEvent event,
            @NonNull LocalDate day,
            @NonNull LocalDate startDate
    ) {

        // Chuoi lap da ket thuc: tu ngay sau ngay cuoi tro di khong con xuat hien.
        LocalDate until = event.getRepeatUntil();
        if (until != null && event.isRecurring() && day.isAfter(until)) {
            return false;
        }

        if (event.getRecurrence() == CalendarEvent.Recurrence.CUSTOM) {
            java.util.List<LocalDate> dates = event.getCustomDates();
            if (!dates.isEmpty()) {
                // Ngay cu the do nguoi dung chon: chi dung cac ngay do.
                return dates.contains(day);
            }
        }

        if (day.isBefore(startDate)) {
            return false;
        }

        switch (event.getRecurrence()) {
            case DAILY:
                return true;

            case WEEKLY: {
                java.util.List<Integer> weekdays = event.getWeekdays();
                if (weekdays.isEmpty()) {
                    // Su kien cu / lich may khong co danh sach thu: cung thu
                    // trong tuan voi ngay bat dau.
                    return day.getDayOfWeek() == startDate.getDayOfWeek();
                }
                return weekdays.contains(day.getDayOfWeek().getValue());
            }

            case CUSTOM: {
                java.util.List<Integer> weekdays = event.getWeekdays();
                if (weekdays.isEmpty()) {
                    // Nguoi dung chon "tuy chon" nhung khong tick thu nao: coi
                    // nhu su kien chi dien ra dung ngay bat dau, thay vi bien
                    // mat khoi lich ma khong co thong bao.
                    return day.isEqual(startDate);
                }
                return weekdays.contains(day.getDayOfWeek().getValue());
            }

            case NONE:
            default:
                return day.isEqual(startDate);
        }
    }

    /**
     * Ban sao cua {@code event} da doi sang {@code day} nhung giu nguyen gio
     * trong ngay va do dai.
     *
     * <p>Nho vay mot su kien lap "9:00-10:00" hien thi dung 9:00-10:00 o moi
     * ngay no xay ra, va bam vao ban sao van mo dung su kien goc (cung id).
     */
    @NonNull
    public static CalendarEvent copyOn(
            @NonNull CalendarEvent event,
            @NonNull LocalDate day,
            @NonNull ZoneId zone
    ) {

        CalendarEvent copy = event.duplicate();

        java.time.LocalTime startTime = Instant.ofEpochMilli(event.getStartMillis())
                .atZone(zone)
                .toLocalTime();
        java.time.LocalTime endTime = Instant.ofEpochMilli(event.getEndMillis())
                .atZone(zone)
                .toLocalTime();

        long startOfDay = day.atStartOfDay(zone).toInstant().toEpochMilli();
        long startOfNextDay = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        long dayLength = startOfNextDay - startOfDay;

        // Cong gio vao nua dem cua ngay dich; neu gio ket thuc nho hon gio bat
        // dau thi su kien vat qua nua dem (vi du 23:00-01:00), nen cong them
        // mot ngay cho moc ket thuc.
        long start = startOfDay + startTime.toNanoOfDay() / 1_000_000L;
        long end = startOfDay + endTime.toNanoOfDay() / 1_000_000L;
        if (end < start) {
            end += dayLength;
        }

        copy.setStartMillis(start);
        copy.setEndMillis(end);
        return copy;
    }

    /**
     * Ngay dau tien tu {@code from} (tinh ca {@code from}) roi vao mot trong cac
     * thu da chon; {@code from} neu danh sach thu rong.
     *
     * <p>Ngay bat dau luu cua su kien lap theo tuan phai la mot lan dien ra that
     * (lich may coi DTSTART la lan dau), nen man hinh luu dung ham nay.
     */
    @NonNull
    public static LocalDate firstWeeklyDay(
            @NonNull LocalDate from,
            @NonNull java.util.Collection<Integer> weekdays
    ) {
        if (weekdays.isEmpty()) {
            return from;
        }
        for (int i = 0; i < 7; i++) {
            LocalDate candidate = from.plusDays(i);
            if (weekdays.contains(weekdayValue(candidate))) {
                return candidate;
            }
        }
        return from;
    }

    /**
     * Thu (1..7) cua mot ngay, dung quy uoc cua {@link CalendarEvent#getWeekdays()}.
     */
    public static int weekdayValue(@NonNull LocalDate day) {
        return day.getDayOfWeek().getValue();
    }

    /**
     * Thu cua mot moc thoi gian, theo mui gio he thong.
     */
    public static int weekdayValueOf(long millis) {
        return weekdayValue(dateOf(millis));
    }

    /** True khi danh sach thu co chua {@code day}. */
    public static boolean weekdaysContain(
            @Nullable java.util.List<Integer> weekdays,
            @NonNull LocalDate day
    ) {
        return weekdays != null && weekdays.contains(weekdayValue(day));
    }
}