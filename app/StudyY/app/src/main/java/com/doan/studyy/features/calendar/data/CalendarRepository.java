package com.doan.studyy.features.calendar.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Kho su kien lich luu offline trong {@code SharedPreferences}.
 *
 * <p>Du lieu la mot mang JSON trong file {@code studyy_calendar}, key
 * {@code events}. Moi thao tac doc/ghi deu {@code synchronized} tren cung mot
 * khoa, va moi lan ghi deu doc lai danh sach hien tai truoc khi sua, nen hai
 * man hinh cung luu mot luc khong ghi de mat su kien cua nhau.
 *
 * <p>Khong dung Room/DB: module chi can mot danh sach nho, va project chua co
 * annotation processor nao.
 */
public final class CalendarRepository {

    private static final String PREF_NAME = "studyy_calendar";
    private static final String KEY_EVENTS = "events";

    private static final Object LOCK = new Object();

    private static volatile CalendarRepository instance;

    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    private CalendarRepository(@NonNull SharedPreferences prefs) {
        this.prefs = prefs;
    }

    /**
     * Instance dung chung, tu khoi tao lan dau.
     *
     * <p>Goi tu Fragment/ViewModel voi {@code requireContext().getApplicationContext()}.
     */
    @NonNull
    public static CalendarRepository get(@NonNull Context context) {
        CalendarRepository current = instance;
        if (current == null) {
            synchronized (LOCK) {
                current = instance;
                if (current == null) {
                    current = new CalendarRepository(
                            context.getApplicationContext()
                                    .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    );
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * Instance da duoc khoi tao truoc do.
     *
     * @throws IllegalStateException neu chua ai goi {@link #get(Context)}
     */
    @NonNull
    public static CalendarRepository get() {
        CalendarRepository current = instance;
        if (current == null) {
            throw new IllegalStateException(
                    "CalendarRepository chưa được khởi tạo. Gọi CalendarRepository.get(context) trước."
            );
        }
        return current;
    }

    /** Tat ca su kien, sap xep theo gio bat dau tang dan. */
    @NonNull
    public List<CalendarEvent> getAll() {
        synchronized (LOCK) {
            return sorted(readAll());
        }
    }

    /**
     * Su kien dien ra trong {@code day}, da doi sang dung ngay do.
     *
     * <p>Su kien lap duoc nhan ban: ban sao giu nguyen id nen bam vao van mo duoc
     * su kien goc o man dieu chinh.
     */
    @NonNull
    public List<CalendarEvent> getForDay(@NonNull LocalDate day) {
        return getForDay(day, ZoneId.systemDefault());
    }

    /** Nhu {@link #getForDay(LocalDate)} nhung chi dinh mui gio (dung trong test). */
    @NonNull
    public List<CalendarEvent> getForDay(@NonNull LocalDate day, @NonNull ZoneId zone) {
        List<CalendarEvent> result = new ArrayList<>();

        synchronized (LOCK) {
            for (CalendarEvent event : readAll()) {
                LocalDate startDate = CalendarRecurrence.dateOf(event.getStartMillis(), zone);
                if (CalendarRecurrence.occursOn(event, day, startDate)) {
                    result.add(CalendarRecurrence.copyOn(event, day, zone));
                }
            }
        }

        return sorted(result);
    }

    /**
     * Danh sach ngay (trong thang) co it nhat mot su kien.
     *
     * <p>Dung cho luoi thang: chi can biet ngay nao to sang, khong can su kien.
     */
    @NonNull
    public List<LocalDate> getDaysWithEvents(@NonNull LocalDate from, @NonNull LocalDate to) {
        List<LocalDate> days = new ArrayList<>();

        if (to.isBefore(from)) {
            return days;
        }

        synchronized (LOCK) {
            List<CalendarEvent> events = readAll();
            for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
                for (CalendarEvent event : events) {
                    LocalDate startDate = CalendarRecurrence.dateOf(event.getStartMillis());
                    if (CalendarRecurrence.occursOn(event, day, startDate)) {
                        days.add(day);
                        break;
                    }
                }
            }
        }

        return days;
    }

    /** True khi ngay do co it nhat mot su kien. */
    public boolean hasEventOn(@NonNull LocalDate day) {
        synchronized (LOCK) {
            for (CalendarEvent event : readAll()) {
                LocalDate startDate = CalendarRecurrence.dateOf(event.getStartMillis());
                if (CalendarRecurrence.occursOn(event, day, startDate)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Chen moi hoac cap nhat theo id.
     *
     * @return chinh doi tuong vua luu (id duoc sinh neu thieu)
     */
    @NonNull
    public CalendarEvent save(@NonNull CalendarEvent event) {
        if (event.getId().isEmpty()) {
            event.setId(java.util.UUID.randomUUID().toString());
        }

        synchronized (LOCK) {
            List<CalendarEvent> events = readAll();
            int existing = indexOf(events, event.getId());
            if (existing >= 0) {
                events.set(existing, event);
            } else {
                events.add(event);
            }
            writeAll(events);
        }

        CalendarSync.push(event);

        return event;
    }

    /** Xoa theo id; khong lam gi neu id khong ton tai. */
    public void delete(@Nullable String id) {
        if (id == null || id.isEmpty()) {
            return;
        }

        synchronized (LOCK) {
            List<CalendarEvent> events = readAll();
            int existing = indexOf(events, id);
            if (existing < 0) {
                return;
            }
            events.remove(existing);
            writeAll(events);
        }

        CalendarSync.remove(id);
    }

    /** Su kien goc theo id, null neu khong con. */
    @Nullable
    public CalendarEvent findById(@Nullable String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }

        synchronized (LOCK) {
            for (CalendarEvent event : readAll()) {
                if (id.equals(event.getId())) {
                    return event;
                }
            }
        }
        return null;
    }

    /** Xoa sach, chi dung cho test/debug. */
    public void clear() {
        synchronized (LOCK) {
            prefs.edit().remove(KEY_EVENTS).apply();
        }
    }

    // ---------------------------------------------------------------- noi bo

    /**
     * Doc toan bo tu prefs. Khong bao gio nem: JSON hong bi coi la rong de
     * nguoi dung van mo duoc man hinh lich thay vi app crash.
     */
    @NonNull
    private List<CalendarEvent> readAll() {
        String raw = prefs.getString(KEY_EVENTS, null);

        if (raw == null || raw.isEmpty()) {
            return new ArrayList<>();
        }

        try {
            Type type = new TypeToken<List<CalendarEvent>>() {
            }.getType();
            List<CalendarEvent> parsed = gson.fromJson(raw, type);
            if (parsed == null) {
                return new ArrayList<>();
            }

            List<CalendarEvent> cleaned = new ArrayList<>(parsed.size());
            for (CalendarEvent event : parsed) {
                if (event != null && !event.getId().isEmpty()) {
                    cleaned.add(event);
                }
            }
            return cleaned;
        } catch (RuntimeException e) {
            // JsonSyntaxException cung la RuntimeException: mot lan sua tay vao
            // file prefs khong duoc lam app khong mo duoc man hinh lich.
            return new ArrayList<>();
        }
    }

    private void writeAll(@NonNull List<CalendarEvent> events) {
        prefs.edit().putString(KEY_EVENTS, gson.toJson(events)).apply();
    }

    @NonNull
    private static List<CalendarEvent> sorted(@NonNull List<CalendarEvent> events) {
        List<CalendarEvent> copy = new ArrayList<>(events);
        Collections.sort(copy, new Comparator<CalendarEvent>() {
            @Override
            public int compare(CalendarEvent left, CalendarEvent right) {
                int byStart = Long.compare(left.getStartMillis(), right.getStartMillis());
                if (byStart != 0) {
                    return byStart;
                }
                return left.getId().compareTo(right.getId());
            }
        });
        return copy;
    }

    private static int indexOf(@NonNull List<CalendarEvent> events, @NonNull String id) {
        for (int i = 0; i < events.size(); i++) {
            if (id.equals(events.get(i).getId())) {
                return i;
            }
        }
        return -1;
    }
}