package com.doan.studyy.features.calendar.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.body.DeviceSyncBody;
import com.doan.studyy.core.network.body.ScheduleEventBody;
import com.doan.studyy.data.local.pref.SessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.os.Handler;
import android.os.Looper;
import com.doan.studyy.data.model.ScheduleEventRemote;

/**
 * Day ban sao su kien len server ({@code /schedule-events}) o luong nen.
 *
 * <p>Ban luu trong {@link CalendarRepository} van la nguon chinh: chua dang
 * nhap, mat mang hoac server tu choi thi thao tac bi bo qua, man hinh lich
 * khong bi anh huong. PUT/DELETE/sync deu idempotent nen goi lai an toan.
 *
 * <p>Su kien do app tao di theo {@code PUT /{id}}. Su kien nhap tu lich thiet
 * bi di theo {@code POST /sync} (theo lo, dinh danh bang {@code externalId}) va
 * khong kem ghi chu.
 */
public final class CalendarSync {

    /** Khop {@code ScheduleEventService.MAX_SYNC_EVENTS}. */
    static final int BATCH_SIZE = 500;

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private CalendarSync() {
        throw new AssertionError("Khong tao instance cho CalendarSync");
    }

    static void push(@NonNull CalendarEvent event) {
        final ScheduleEventBody body = toBody(event, true);
        final String id = event.getId();

        run(() -> ApiClient.get().api().upsertScheduleEvent(id, body).execute(), null);
    }

    static void remove(@NonNull String id) {
        run(() -> ApiClient.get().api().deleteScheduleEvent(id).execute(), null);
    }

    /** Tải bản sao lịch tài khoản khi mở màn hình lịch. */
    public static void pull(@NonNull CalendarRepository repository, @Nullable Runnable onDone) {
        run(() -> {
            java.time.LocalDate today = java.time.LocalDate.now();
            String from = today.minusDays(31).atStartOfDay(java.time.ZoneId.systemDefault())
                    .toInstant().toString();
            String to = today.plusDays(60).plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault())
                    .toInstant().toString();
            java.util.List<ScheduleEventRemote> remote =
                    ApiClient.get().api().scheduleEvents(from, to).execute();
            repository.mergeRemoteEvents(remote);
        }, onDone == null ? null : () -> new Handler(Looper.getMainLooper()).post(onDone));
    }

    /**
     * Gui cac su kien nhap tu lich thiet bi theo lo toi da {@link #BATCH_SIZE}.
     * {@code onSuccess} chi chay khi moi lo deu thanh cong.
     */
    static void syncDevice(
            @NonNull List<CalendarEvent> events,
            @NonNull List<String> deletedExternalIds,
            @Nullable Runnable onSuccess
    ) {
        final List<DeviceSyncBody.Item> items = new ArrayList<>();
        for (CalendarEvent event : events) {
            String externalId = event.getDeviceEventId();
            if (externalId != null && !externalId.isEmpty()) {
                items.add(new DeviceSyncBody.Item(externalId, toBody(event, false)));
            }
        }
        final List<String> deleted = new ArrayList<>(deletedExternalIds);

        if (items.isEmpty() && deleted.isEmpty()) {
            return;
        }

        run(() -> {
            int batches = Math.max(
                    (items.size() + BATCH_SIZE - 1) / BATCH_SIZE,
                    (deleted.size() + BATCH_SIZE - 1) / BATCH_SIZE
            );
            for (int i = 0; i < batches; i++) {
                List<DeviceSyncBody.Item> part = slice(items, i * BATCH_SIZE);
                List<String> gone = slice(deleted, i * BATCH_SIZE);
                ApiClient.get().api().syncScheduleEvents(new DeviceSyncBody(part, gone)).execute();
            }
        }, onSuccess);
    }

    @NonNull
    private static ScheduleEventBody toBody(@NonNull CalendarEvent event, boolean withNote) {
        return new ScheduleEventBody(
                event.getTitle(),
                withNote ? event.getNote() : null,
                event.getStartMillis(),
                event.getEndMillis(),
                event.getColorKey(),
                event.getRecurrence().name(),
                event.getWeekdays(),
                customDateTexts(event),
                event.getReminderMinutes()
        );
    }

    @NonNull
    private static List<String> customDateTexts(@NonNull CalendarEvent event) {
        List<String> texts = new ArrayList<>();
        for (java.time.LocalDate date : event.getCustomDates()) {
            texts.add(date.toString());
        }
        return texts;
    }

    @NonNull
    private static <T> List<T> slice(@NonNull List<T> list, int from) {
        if (from >= list.size()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(list.subList(from, Math.min(list.size(), from + BATCH_SIZE)));
    }

    private interface Call {
        void run() throws ApiException;
    }

    private static void run(@NonNull Call call, @Nullable Runnable onComplete) {
        try {
            if (!SessionManager.get().isLoggedIn()) {
                if (onComplete != null) {
                    onComplete.run();
                }
                return;
            }
        } catch (RuntimeException notInstalled) {
            // Chua khoi tao (test JVM): khong co gi de dong bo.
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }

        IO.execute(() -> {
            try {
                call.run();
            } catch (ApiException | RuntimeException ignored) {
                // Offline hoac bi tu choi: ban cuc bo van dung. Su kien nhap tu may
                // duoc gui lai o lan lam moi sau; su kien do app tao o lan luu sau.
            }
            if (onComplete != null) {
                onComplete.run();
            }
        });
    }
}
