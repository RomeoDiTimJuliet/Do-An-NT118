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
 * Dong bo hai chieu giua {@link CalendarRepository} va lich thiet bi.
 *
 * <p>Moi thao tac chay tuan tu tren mot luong nen duy nhat, nen "ghi vao lich
 * may" va "doc lai lich may" khong chen nhau (neu chen, su kien vua them se bi
 * doc ve va nhan doi). Khong co quyen lich thi moi ham la no-op.
 */
public final class DeviceCalendarSync {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    /** Su kien vua bi xoa trong app nhung chua kip xoa tren may: dung de khong nhap lai. */
    private static final Set<String> PENDING_DELETES = ConcurrentHashMap.newKeySet();

    private static volatile Handler main;

    private DeviceCalendarSync() {
        throw new AssertionError("Khong tao instance cho DeviceCalendarSync");
    }

    /**
     * Doc lich thiet bi va gop vao kho cuc bo, roi goi {@code onDone} tren luong chinh.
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
                // Lich may loi: giu nguyen ban cuc bo.
                return;
            } finally {
                if (onDone != null) {
                    mainHandler().post(onDone);
                }
            }
        });
    }

    /** True khi su kien tren may dang cho xoa; {@code mergeDeviceEvents} khong duoc nhap lai. */
    static boolean isPendingDelete(@Nullable String deviceEventId) {
        return deviceEventId != null && PENDING_DELETES.contains(deviceEventId);
    }

    /** Ghi su kien vua luu trong app xuong lich may (them moi hoac sua). */
    static void mirrorSave(@NonNull Context context, @NonNull CalendarEvent snapshot) {
        final Context app = context.getApplicationContext();
        if (!DeviceCalendar.canWrite(app)) {
            return;
        }

        IO.execute(() -> {
            try {
                // Doc lai id moi nhat: lan luu truoc co the da gan deviceEventId
                // trong luc tac vu nay cho trong hang doi (tranh insert hai lan).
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
                // Ban cuc bo van dung.
            }
        });
    }

    /** Xoa su kien tuong ung tren lich may. */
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
                // Ban cuc bo da xoa.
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
