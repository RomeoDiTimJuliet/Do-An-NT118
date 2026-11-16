package com.doan.studyy.features.calendar.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.body.ScheduleEventBody;
import com.doan.studyy.data.local.pref.SessionManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Day ban sao su kien len server ({@code /schedule-events}) o luong nen.
 *
 * <p>Ban luu trong {@link CalendarRepository} van la nguon chinh: chua dang
 * nhap, mat mang hoac server tu choi thi thao tac bi bo qua, man hinh lich
 * khong bi anh huong. PUT/DELETE deu idempotent theo id nen goi lai an toan.
 */
final class CalendarSync {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private CalendarSync() {
        throw new AssertionError("Khong tao instance cho CalendarSync");
    }

    static void push(@NonNull CalendarEvent event) {
        final ScheduleEventBody body = new ScheduleEventBody(
                event.getTitle(),
                event.getNote(),
                event.getStartMillis(),
                event.getEndMillis(),
                event.getColorKey(),
                event.getRecurrence().name(),
                event.getWeekdays()
        );
        final String id = event.getId();

        run(() -> ApiClient.get().api().upsertScheduleEvent(id, body).execute());
    }

    static void remove(@NonNull String id) {
        run(() -> ApiClient.get().api().deleteScheduleEvent(id).execute());
    }

    private interface Call {
        void run() throws ApiException;
    }

    private static void run(@NonNull Call call) {
        try {
            if (!SessionManager.get().isLoggedIn()) {
                return;
            }
        } catch (RuntimeException notInstalled) {
            // Chua khoi tao (test JVM): khong co gi de dong bo.
            return;
        }

        IO.execute(() -> {
            try {
                call.run();
            } catch (ApiException | RuntimeException ignored) {
                // Offline hoac bi tu choi: ban cuc bo van dung, lan luu sau se thu lai.
            }
        });
    }
}
