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
import com.doan.studyy.data.model.ScheduleEventRemote;

/**
 * Kho sự kiện lịch lưu offline trong {@code SharedPreferences}.
 *
 * <p>Dữ liệu là một mảng JSON trong file {@code studyy_calendar}, key
 * {@code events}. Mọi thao tác đọc/ghi đều {@code synchronized} trên cùng một
 * khóa, và mỗi lần ghi đều đọc lại danh sách hiện tại trước khi sửa, nên hai
 * màn hình cùng lưu một lúc không ghi đè mất sự kiện của nhau.
 *
 * <p>Không dùng Room/DB: module chỉ cần một danh sách nhỏ, và project chưa có
 * annotation processor nào.
 */
public final class CalendarRepository {

    private static final String PREF_NAME = "studyy_calendar";
    private static final String KEY_EVENTS = "events";
    private static final String KEY_SYNC_DEVICE = "sync_device_to_server";

    private static final Object LOCK = new Object();

    private static volatile CalendarRepository instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    private CalendarRepository(@NonNull Context appContext, @NonNull SharedPreferences prefs) {
        this.appContext = appContext;
        this.prefs = prefs;
    }

    /**
     * Instance dùng chung, tự khởi tạo lần đầu.
     *
     * <p>Gọi từ Fragment/ViewModel với {@code requireContext().getApplicationContext()}.
     */
    @NonNull
    public static CalendarRepository get(@NonNull Context context) {
        CalendarRepository current = instance;
        if (current == null) {
            synchronized (LOCK) {
                current = instance;
                if (current == null) {
                    Context app = context.getApplicationContext();
                    current = new CalendarRepository(
                            app,
                            app.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                    );
                    instance = current;
                }
            }
        }
        return current;
    }

    /**
     * Instance đã được khởi tạo trước đó.
     *
     * @throws IllegalStateException nếu chưa ai gọi {@link #get(Context)}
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

    /** Tất cả sự kiện, sắp xếp theo giờ bắt đầu tăng dần. */
    @NonNull
    public List<CalendarEvent> getAll() {
        synchronized (LOCK) {
            return sorted(readAll());
        }
    }

    /**
     * Sự kiện diễn ra trong {@code day}, đã đổi sang đúng ngày đó.
     *
     * <p>Sự kiện lặp được nhân bản: bản sao giữ nguyên id nên bấm vào vẫn mở được
     * sự kiện gốc ở màn điều chỉnh.
     */
    @NonNull
    public List<CalendarEvent> getForDay(@NonNull LocalDate day) {
        return getForDay(day, ZoneId.systemDefault());
    }

    /** Như {@link #getForDay(LocalDate)} nhưng chỉ định múi giờ (dùng trong test). */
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
     * Danh sách ngày (trong tháng) có ít nhất một sự kiện.
     *
     * <p>Dùng cho lưới tháng: chỉ cần biết ngày nào tô sáng, không cần sự kiện.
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

    /** True khi ngày đó có ít nhất một sự kiện. */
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
     * Chèn mới hoặc cập nhật theo id.
     *
     * @return chính đối tượng vừa lưu (id được sinh nếu thiếu)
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
                if (event.getDeviceEventId() == null) {
                    event.setDeviceEventId(events.get(existing).getDeviceEventId());
                }
                if (events.get(existing).isFromDevice()) {
                    event.setFromDevice(true);
                }
                events.set(existing, event);
            } else {
                events.add(event);
            }
            writeAll(events);
        }

        if (event.isFromDevice()) {
            pushDevice(java.util.Collections.singletonList(event), new ArrayList<>());
        } else {
            CalendarSync.push(event);
        }
        DeviceCalendarSync.mirrorSave(appContext, event.duplicate());

        return event;
    }

    /**
     * Gộp sự kiện đọc từ lịch thiết bị: thêm mới, cập nhật nội dung, và gỡ sự
     * kiện đã bị xóa trên máy. Sự kiện do app tạo (chưa có deviceEventId) không bị động tới.
     * Chạy ở luồng nền của {@link DeviceCalendarSync}.
     */
    void mergeDeviceEvents(@NonNull List<CalendarEvent> device) {
        List<CalendarEvent> changed = new ArrayList<>();
        List<CalendarEvent> removedEvents = new ArrayList<>();
        List<String> becamePrivate = new ArrayList<>();

        synchronized (LOCK) {
            List<CalendarEvent> events = readAll();
            boolean dirty = false;

            java.util.Set<String> seen = new java.util.HashSet<>();
            for (CalendarEvent incoming : device) {
                String deviceId = incoming.getDeviceEventId();
                if (deviceId == null) {
                    continue;
                }
                seen.add(deviceId);

                // Kiểm tra trong khóa: người dùng có thể vừa xóa sự kiện này.
                if (DeviceCalendarSync.isPendingDelete(deviceId)) {
                    continue;
                }

                CalendarEvent local = null;
                for (CalendarEvent candidate : events) {
                    if (deviceId.equals(candidate.getDeviceEventId())) {
                        local = candidate;
                        break;
                    }
                }

                if (local == null) {
                    events.add(incoming);
                    changed.add(incoming);
                    dirty = true;
                } else if (!local.isFromDevice()) {
                    // App-created event may also be mirrored into CalendarContract.
                    // Its provider copy is not the source of truth for this record.
                    continue;
                } else if (differs(local, incoming)) {
                    if (incoming.isLocalOnly() && !local.isLocalOnly()) {
                        // Vừa đổi sang riêng tư: gỡ bản đã gửi lên server.
                        becamePrivate.add(deviceId);
                    }
                    local.setLocalOnly(incoming.isLocalOnly());
                    local.setTitle(incoming.getTitle());
                    local.setNote(incoming.getNote());
                    local.setStartMillis(incoming.getStartMillis());
                    local.setEndMillis(incoming.getEndMillis());
                    local.setRecurrence(incoming.getRecurrence());
                    local.setWeekdays(incoming.getWeekdays());
                    local.setCustomDates(incoming.getCustomDates());
                    local.setRepeatUntil(incoming.getRepeatUntil());
                    changed.add(local);
                    dirty = true;
                }
            }

            // Đọc bị cắt ở MAX_EVENTS hoặc ngoài cửa sổ LOOKBACK thì không thể kết luận "đã xóa".
            if (device.size() < DeviceCalendar.MAX_EVENTS) {
                long cutoff = System.currentTimeMillis() - DeviceCalendar.LOOKBACK_MILLIS;
                for (int i = events.size() - 1; i >= 0; i--) {
                    CalendarEvent local = events.get(i);
                    String deviceId = local.getDeviceEventId();
                    if (deviceId != null
                            && local.isFromDevice()
                            && !seen.contains(deviceId)
                            && (local.isRecurring() || local.getStartMillis() >= cutoff)) {
                        events.remove(i);
                        removedEvents.add(local);
                        dirty = true;
                    }
                }
            }

            if (dirty) {
                writeAll(events);
            }
        }

        List<CalendarEvent> deviceBatch = new ArrayList<>();
        for (CalendarEvent event : changed) {
            if (event.isFromDevice()) {
                deviceBatch.add(event);
            } else {
                CalendarSync.push(event);
            }
        }
        List<String> deletedExternalIds = new ArrayList<>(becamePrivate);
        for (CalendarEvent event : removedEvents) {
            if (event.isFromDevice()) {
                deletedExternalIds.add(event.getDeviceEventId());
            } else {
                CalendarSync.remove(event.getId());
            }
        }
        // Always retry the complete current device snapshot. A failed upload must
        // not disappear just because the event itself did not change locally.
        if (isDeviceSyncEnabled()) {
            deviceBatch.clear();
            for (CalendarEvent current : getAll()) {
                if (current.isFromDevice() && current.getDeviceEventId() != null) {
                    deviceBatch.add(current);
                }
            }
        }
        pushDevice(deviceBatch, deletedExternalIds);
    }

    /** Đồng bộ lịch thiết bị lên server đang bật (mặc định tắt). */
    public boolean isDeviceSyncEnabled() {
        return prefs.getBoolean(KEY_SYNC_DEVICE, false);
    }

    /** Gộp lịch server vào bản sao cục bộ, không đẩy ngược lại server. */
    public void mergeRemoteEvents(@Nullable List<ScheduleEventRemote> remote) {
        if (remote == null || remote.isEmpty()) {
            return;
        }
        synchronized (LOCK) {
            List<CalendarEvent> events = readAll();
            for (ScheduleEventRemote item : remote) {
                if (item == null || item.getStartAt() == null || item.getEndAt() == null) {
                    continue;
                }
                // Device events belong to another device's calendar provider.
                if ("DEVICE".equals(item.getSource()) || item.getExternalId() != null) {
                    continue;
                }
                long start;
                long end;
                try {
                    start = java.time.Instant.parse(item.getStartAt()).toEpochMilli();
                    end = java.time.Instant.parse(item.getEndAt()).toEpochMilli();
                } catch (RuntimeException ignored) {
                    continue;
                }
                CalendarEvent incoming = CalendarEvent.create(
                        item.getTitle() == null ? "(Không tiêu đề)" : item.getTitle(),
                        item.getNote(), start, end);
                incoming.setColorKey(item.getColorKey());
                incoming.setReminderMinutes(item.getReminderMinutes());
                try {
                    incoming.setRecurrence(item.getRecurrence() == null
                            ? CalendarEvent.Recurrence.NONE
                            : CalendarEvent.Recurrence.valueOf(item.getRecurrence()));
                } catch (IllegalArgumentException ignored) {
                    incoming.setRecurrence(CalendarEvent.Recurrence.NONE);
                }
                java.util.List<java.time.LocalDate> dates = new java.util.ArrayList<>();
                for (String value : item.getCustomDates()) {
                    try { dates.add(java.time.LocalDate.parse(value)); } catch (RuntimeException ignored) { }
                }
                incoming.setCustomDates(dates);
                incoming.setWeekdays(item.getWeekdays());
                int index = -1;
                for (int i = 0; i < events.size(); i++) {
                    CalendarEvent current = events.get(i);
                    if (item.getId() != null && item.getId().equals(current.getId())) {
                        index = i;
                        break;
                    }
                }
                if (item.getId() != null) {
                    incoming.setId(item.getId());
                }
                if (index >= 0) {
                    CalendarEvent existing = events.get(index);
                    incoming.setId(existing.getId());
                    // Keep local provider linkage and local-only metadata. The
                    // server APP payload does not know these fields.
                    incoming.setDeviceEventId(existing.getDeviceEventId());
                    incoming.setFromDevice(existing.isFromDevice());
                    incoming.setLocalOnly(existing.isLocalOnly());
                    incoming.setRepeatUntil(existing.getRepeatUntil());
                    events.set(index, incoming);
                } else {
                    events.add(incoming);
                }
            }
            writeAll(events);
        }
    }

    /**
     * Bật/tắt gửi sự kiện nhập từ lịch thiết bị lên server.
     *
     * <p>Bật: gửi ngay các sự kiện đang có. Tắt: gỡ chúng khỏi server để dữ
     * liệu đã gửi không nằm lại ngoài ý muốn.
     */
    public void setDeviceSyncEnabled(boolean enabled) {
        List<CalendarEvent> deviceEvents = new ArrayList<>();
        synchronized (LOCK) {
            prefs.edit().putBoolean(KEY_SYNC_DEVICE, enabled).apply();
            for (CalendarEvent event : readAll()) {
                if (event.isFromDevice() && event.getDeviceEventId() != null) {
                    deviceEvents.add(event);
                }
            }
        }

        if (enabled) {
            pushDevice(deviceEvents, new ArrayList<>());
            return;
        }

        List<String> ids = new ArrayList<>();
        for (CalendarEvent event : deviceEvents) {
            ids.add(event.getDeviceEventId());
        }
        CalendarSync.syncDevice(new ArrayList<>(), ids, null);
    }

    /**
     * Gửi sự kiện nhập từ máy. Chỉ gửi khi người dùng đã bật đồng bộ và bỏ qua
     * sự kiện riêng tư; yêu cầu xóa luôn được gửi (xóa trên server không rò rỉ gì).
     */
    private void pushDevice(@NonNull List<CalendarEvent> events, @NonNull List<String> deleted) {
        List<CalendarEvent> allowed = new ArrayList<>();
        if (isDeviceSyncEnabled()) {
            for (CalendarEvent event : events) {
                if (!event.isLocalOnly()) {
                    allowed.add(event);
                }
            }
        }
        CalendarSync.syncDevice(allowed, deleted, null);
    }

    /** Gắn id sự kiện trên lịch máy cho sự kiện vừa được ghi xuống máy. */
    void linkDevice(@NonNull String id, @NonNull String deviceEventId) {
        synchronized (LOCK) {
            List<CalendarEvent> events = readAll();
            int index = indexOf(events, id);
            if (index < 0) {
                // Đã bị xóa trong lúc đang ghi xuống máy: gỡ bản vừa tạo trên máy.
                DeviceCalendarSync.mirrorDelete(appContext, deviceEventId);
                return;
            }
            events.get(index).setDeviceEventId(deviceEventId);
            writeAll(events);
        }
    }

    private static boolean differs(@NonNull CalendarEvent a, @NonNull CalendarEvent b) {
        return !a.getTitle().equals(b.getTitle())
                || !java.util.Objects.equals(a.getNote(), b.getNote())
                || a.getStartMillis() != b.getStartMillis()
                || a.getEndMillis() != b.getEndMillis()
                || a.isLocalOnly() != b.isLocalOnly()
                || a.getRecurrence() != b.getRecurrence()
                || !a.getWeekdays().equals(b.getWeekdays())
                || !a.getCustomDates().equals(b.getCustomDates())
                || !java.util.Objects.equals(a.getRepeatUntil(), b.getRepeatUntil());
    }

    /** Xóa theo id; không làm gì nếu id không tồn tại. */
    public void delete(@Nullable String id) {
        if (id == null || id.isEmpty()) {
            return;
        }

        String deviceEventId;
        boolean fromDevice;
        synchronized (LOCK) {
            List<CalendarEvent> events = readAll();
            int existing = indexOf(events, id);
            if (existing < 0) {
                return;
            }
            CalendarEvent gone = events.remove(existing);
            deviceEventId = gone.getDeviceEventId();
            fromDevice = gone.isFromDevice();
            writeAll(events);
        }

        if (fromDevice && deviceEventId != null) {
            pushDevice(new ArrayList<>(), java.util.Collections.singletonList(deviceEventId));
        } else {
            CalendarSync.remove(id);
        }
        DeviceCalendarSync.mirrorDelete(appContext, deviceEventId);
    }

    /** Sự kiện gốc theo id, null nếu không còn. */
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

    /** Xóa sạch, chỉ dùng cho test/debug. */
    public void clear() {
        synchronized (LOCK) {
            prefs.edit().remove(KEY_EVENTS).apply();
            CalendarReminderScheduler.reschedule(appContext);
        }
    }

    // ---------------------------------------------------------------- nội bộ

    /**
     * Đọc toàn bộ từ prefs. Không bao giờ ném: JSON hỏng bị coi là rỗng để
     * người dùng vẫn mở được màn hình lịch thay vì app crash.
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
            // JsonSyntaxException cũng là RuntimeException: một lần sửa tay vào
            // file prefs không được làm app không mở được màn hình lịch.
            return new ArrayList<>();
        }
    }

    private void writeAll(@NonNull List<CalendarEvent> events) {
        prefs.edit().putString(KEY_EVENTS, gson.toJson(events)).apply();
        CalendarReminderScheduler.reschedule(appContext);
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
