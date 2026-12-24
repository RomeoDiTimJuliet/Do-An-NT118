package com.doan.studyy.features.calendar.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Đồng bộ hai chiều giữa {@link CalendarRepository} và lịch thiết bị.
 *
 * <p>Mọi thao tác chạy tuần tự trên một luồng nền duy nhất, nên "ghi vào lịch
 * máy" và "đọc lại lịch máy" không chèn nhau (nếu chèn, sự kiện vừa thêm sẽ bị
 * đọc về và nhân đôi). Không có quyền lịch thì mọi hàm là no-op.
 */
public final class DeviceCalendarSync {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    /** Sự kiện vừa bị xóa trong app nhưng chưa kịp xóa trên máy: dùng để không nhập lại. */
    private static final Set<String> PENDING_DELETES = ConcurrentHashMap.newKeySet();

    private static volatile Handler main;

    private DeviceCalendarSync() {
        throw new AssertionError("Không tạo instance cho DeviceCalendarSync");
    }

    /**
     * Đọc lịch thiết bị và gộp vào kho cục bộ, rồi gọi {@code onDone} trên luồng chính.
     * Gọi {@code onDone} cả khi chưa có quyền hoặc nhà cung cấp lịch lỗi.
     */
    public static void refresh(@NonNull Context context, @Nullable Runnable onDone) {
        final Context app = context.getApplicationContext();
        if (!DeviceCalendar.canRead(app)) {
            if (onDone != null) {
                mainHandler().post(onDone);
            }
            return;
        }

        IO.execute(() -> {
            try {
                List<CalendarEvent> device = DeviceCalendar.readEvents(app);
                if (device == null) {
                    return;
                }

                device.removeIf(e -> e.getDeviceEventId() != null
                        && PENDING_DELETES.contains(e.getDeviceEventId()));

                CalendarRepository.get(app).mergeDeviceEvents(device);
            } catch (RuntimeException ignored) {
                // Lịch máy lỗi: giữ nguyên bản cục bộ.
                return;
            } finally {
                if (onDone != null) {
                    mainHandler().post(onDone);
                }
            }
        });
    }

    /** True khi sự kiện trên máy đang chờ xóa; {@code mergeDeviceEvents} không được nhập lại. */
    static boolean isPendingDelete(@Nullable String deviceEventId) {
        return deviceEventId != null && PENDING_DELETES.contains(deviceEventId);
    }

    /** Ghi sự kiện vừa lưu trong app xuống lịch máy (thêm mới hoặc sửa). */
    static void mirrorSave(@NonNull Context context, @NonNull CalendarEvent snapshot) {
        final Context app = context.getApplicationContext();
        if (!DeviceCalendar.canWrite(app)) {
            return;
        }

        IO.execute(() -> {
            try {
                // Đọc lại id mới nhất: lần lưu trước có thể đã gán deviceEventId
                // trong lúc tác vụ này chờ trong hàng đợi (tránh insert hai lần).
                CalendarEvent latest = CalendarRepository.get(app).findById(snapshot.getId());
                if (latest == null) {
                    return;
                }
                if (latest.getDeviceEventId() != null) {
                    snapshot.setDeviceEventId(latest.getDeviceEventId());
                    DeviceCalendar.update(app, snapshot);
                    return;
                }

                String deviceId = DeviceCalendar.insert(app, snapshot);
                if (deviceId != null) {
                    CalendarRepository.get(app).linkDevice(snapshot.getId(), deviceId);
                }
            } catch (RuntimeException ignored) {
                // Bản cục bộ vẫn đúng.
            }
        });
    }

    /** Xóa sự kiện tương ứng trên lịch máy. */
    static void mirrorDelete(@NonNull Context context, @Nullable String deviceEventId) {
        if (deviceEventId == null) {
            return;
        }

        final Context app = context.getApplicationContext();
        if (!DeviceCalendar.canWrite(app)) {
            return;
        }

        PENDING_DELETES.add(deviceEventId);
        IO.execute(() -> {
            try {
                DeviceCalendar.delete(app, deviceEventId);
            } catch (RuntimeException ignored) {
                // Bản cục bộ đã xóa.
            } finally {
                PENDING_DELETES.remove(deviceEventId);
            }
        });
    }

    @NonNull
    private static Handler mainHandler() {
        Handler handler = main;
        if (handler == null) {
            handler = new Handler(Looper.getMainLooper());
            main = handler;
        }
        return handler;
    }
}
