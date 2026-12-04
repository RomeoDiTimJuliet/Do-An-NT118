package com.doan.studyy.features.test.tracking;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.doan.studyy.MainActivity;
import com.doan.studyy.R;

import java.util.Locale;

/**
 * Foreground service giữ đồng hồ đếm ngược bài kiểm tra tiếp tục chạy khi màn hình tắt
 * và hiển thị thời gian còn lại (hoặc thông báo hết thời gian) trên thanh thông báo / màn hình khóa.
 */
public final class TestTimeService extends Service {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final String TAG = "TestTimeService";

    private static final String CHANNEL_ID = "studyy_test_timer";
    private static final int NOTIFICATION_ID = 0x5702;

    public static final String ACTION_START = "com.doan.studyy.action.TEST_TIMER_START";
    public static final String EXTRA_END_TIME_MS = "extra_end_time_ms";
    public static final String TIME_UP_MESSAGE = "Hết thời gian, quay lại nhận kết quả";

    // cờ trạng thái service đang chạy và mốc kết thúc đang theo dõi
    private static volatile boolean running;
    private static volatile long activeEndTimeMs;
    @Nullable
    private static volatile TestTimeService current;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    @Nullable
    private PowerManager.WakeLock cpuLock;
    private boolean foregroundStarted;
    private long endTimeMs;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (current != TestTimeService.this) {
                return;
            }
            long remainingMs = getRemainingMs(endTimeMs, System.currentTimeMillis());
            if (remainingMs <= 0L) {
                handleTimeUp();
                return;
            }
            notifySafe(buildCountdownNotification(remainingMs));
            scheduleNextTick(remainingMs);
        }
    };

    public TestTimeService() {
    }


    // ==================== ĐIỀU KHIỂN SERVICE (START / STOP) ====================

    /**
     * Khởi động hoặc cập nhật đồng hồ thông báo với mốc thời gian kết thúc bài kiểm tra.
     */
    public static void start(@NonNull Context context, long endTimeMs) {
        if (endTimeMs <= 0L) {
            return;
        }
        if (running && activeEndTimeMs == endTimeMs) {
            refreshNotificationIfRunning();
            return;
        }

        running = true;
        activeEndTimeMs = endTimeMs;

        Context appContext = context.getApplicationContext();
        Intent intent = new Intent(appContext, TestTimeService.class)
                .setAction(ACTION_START)
                .putExtra(EXTRA_END_TIME_MS, endTimeMs);

        try {
            ContextCompat.startForegroundService(appContext, intent);
        } catch (RuntimeException e) {
            running = false;
            activeEndTimeMs = 0L;
            Log.w(TAG, "Không khởi động được foreground service đếm giờ kiểm tra", e);
        }
    }

    /**
     * Đăng lại thông báo hiện tại nếu service đang chạy (dùng sau khi được cấp quyền POST_NOTIFICATIONS).
     */
    public static void refreshNotificationIfRunning() {
        TestTimeService service = current;
        if (service != null) {
            service.mainHandler.post(service::postCurrentNotification);
        }
    }

    /**
     * Dừng service và xóa thông báo đếm giờ (cả khi đang đếm hoặc đã hết giờ) khi nộp bài / thoát bài.
     */
    public static void stop(@NonNull Context context) {
        running = false;
        activeEndTimeMs = 0L;

        Context appContext = context.getApplicationContext();
        try {
            appContext.stopService(new Intent(appContext, TestTimeService.class));
        } catch (RuntimeException e) {
            Log.w(TAG, "Không dừng được TestTimeService", e);
        }

        NotificationManager manager = appContext.getSystemService(NotificationManager.class);
        if (manager != null) {
            try {
                manager.cancel(NOTIFICATION_ID);
            } catch (RuntimeException ignored) {
            }
        }
    }


    // ==================== VÒNG ĐỜI SERVICE (LIFECYCLE) ====================

    @Override
    public void onCreate() {
        super.onCreate();
        current = this;
        createChannel(this);
    }

    @Override
    public int onStartCommand(@Nullable Intent intent, int flags, int startId) {
        running = true;
        if (intent != null && intent.hasExtra(EXTRA_END_TIME_MS)) {
            endTimeMs = intent.getLongExtra(EXTRA_END_TIME_MS, activeEndTimeMs);
        } else {
            endTimeMs = activeEndTimeMs;
        }

        long remainingMs = getRemainingMs(endTimeMs, System.currentTimeMillis());
        Notification initialNotification = remainingMs > 0L
                ? buildCountdownNotification(remainingMs)
                : buildTimeUpNotification();

        if (!startForegroundCompat(startId, initialNotification)) {
            return START_NOT_STICKY;
        }

        if (endTimeMs <= 0L) {
            teardown(true);
            return START_NOT_STICKY;
        }

        if (remainingMs <= 0L) {
            handleTimeUp();
            return START_NOT_STICKY;
        }

        acquireCpuLock(remainingMs);
        mainHandler.removeCallbacks(tickRunnable);
        scheduleNextTick(remainingMs);

        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(@NonNull Intent intent) {
        return null;
    }

    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        teardown(true);
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        teardown(false);
        super.onDestroy();
    }

    // Dọn dẹp tài nguyên; chỉ xóa notification nếu stopForeground chưa được detach trước đó
    private void teardown(boolean stopSelfNow) {
        boolean isCurrent = (current == this);
        if (isCurrent) {
            current = null;
            running = false;
            activeEndTimeMs = 0L;
        }

        mainHandler.removeCallbacks(tickRunnable);
        releaseCpuLock();

        if (foregroundStarted) {
            foregroundStarted = false;
            try {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
            } catch (RuntimeException e) {
                Log.w(TAG, "Lỗi tắt foreground service", e);
            }
        }

        if (stopSelfNow && isCurrent) {
            stopSelf();
        }
    }

    private boolean startForegroundCompat(int startId, @NonNull Notification notification) {
        if (foregroundStarted) {
            notifySafe(notification);
            return true;
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                );
            } else {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, 0);
            }
            foregroundStarted = true;
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "Không vào được foreground, dừng service", e);
            if (current == this) {
                current = null;
                running = false;
                activeEndTimeMs = 0L;
            }
            stopSelf(startId);
            return false;
        }
    }


    // ==================== ĐẾM GIỜ & THÔNG BÁO (TIMER & NOTIFICATION) ====================

    // Tính thời gian còn lại (milliseconds) dựa trên mốc endTime và thời điểm hiện tại
    public static long getRemainingMs(long endTimeMs, long nowMs) {
        if (endTimeMs <= 0L) {
            return 0L;
        }
        return Math.max(0L, endTimeMs - nowMs);
    }

    // Định dạng thời gian còn lại sang mm:ss (hoặc hh:mm:ss khi >= 60 phút)
    @SuppressLint("DefaultLocale")
    @NonNull
    public static String formatRemainingTime(long remainingMs) {
        int totalSeconds = (int) (Math.max(0L, remainingMs) / 1000L);
        int hour = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;

        if (hour != 0) {
            return String.format("%02d:%02d:%02d", hour, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }

    // Tạo nội dung hiển thị trên thanh thông báo theo trạng thái còn giờ hoặc đã hết giờ
    @NonNull
    public static String buildNotificationText(
            long remainingMs,
            @NonNull String remainingTemplate,
            @NonNull String timeUpText
    ) {
        if (remainingMs <= 0L) {
            return timeUpText;
        }
        return String.format(Locale.getDefault(), remainingTemplate, formatRemainingTime(remainingMs));
    }

    private void scheduleNextTick(long remainingMs) {
        long delayMs = Math.min(1000L, Math.max(100L, remainingMs));
        mainHandler.postDelayed(tickRunnable, delayMs);
    }

    private void postCurrentNotification() {
        if (current != this) {
            return;
        }
        long remainingMs = getRemainingMs(endTimeMs, System.currentTimeMillis());
        if (remainingMs <= 0L) {
            handleTimeUp();
            return;
        }
        notifySafe(buildCountdownNotification(remainingMs));
    }

    // Khi hết giờ: detach foreground và giữ thông báo "Hết thời gian, quay lại nhận kết quả" trên thanh thông báo
    private void handleTimeUp() {
        mainHandler.removeCallbacks(tickRunnable);
        releaseCpuLock();

        if (foregroundStarted) {
            foregroundStarted = false;
            try {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH);
            } catch (RuntimeException e) {
                Log.w(TAG, "Lỗi detach foreground khi hết giờ", e);
            }
        }

        notifySafe(buildTimeUpNotification());

        if (current == this) {
            current = null;
            running = false;
            activeEndTimeMs = 0L;
        }
        stopSelf();
    }

    private void notifySafe(@NonNull Notification notification) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        try {
            manager.notify(NOTIFICATION_ID, notification);
        } catch (RuntimeException e) {
            Log.w(TAG, "Không thể cập nhật thông báo đồng hồ kiểm tra", e);
        }
    }

    @NonNull
    private PendingIntent createOpenAppIntent() {
        Intent openIntent = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(
                this,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    @NonNull
    private Notification buildCountdownNotification(long remainingMs) {
        String contentText = buildNotificationText(
                remainingMs,
                getString(R.string.notif_test_timer_remaining),
                getString(R.string.notif_test_timer_time_up)
        );
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_studyy_timer)
                .setContentTitle(getString(R.string.notif_test_timer_title))
                .setContentText(contentText)
                .setContentIntent(createOpenAppIntent())
                .setOngoing(true)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .build();
    }

    @NonNull
    private Notification buildTimeUpNotification() {
        String timeUpText = getString(R.string.notif_test_timer_time_up);
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_studyy_timer)
                .setContentTitle(getString(R.string.notif_test_timer_title))
                .setContentText(timeUpText)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(timeUpText))
                .setContentIntent(createOpenAppIntent())
                .setOngoing(false)
                .setAutoCancel(true)
                .setSilent(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .build();
    }

    private static void createChannel(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_test_timer_channel),
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription(context.getString(R.string.notif_test_timer_channel_desc));
        channel.setSound(null, null);
        channel.enableVibration(false);
        channel.setShowBadge(false);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

        manager.createNotificationChannel(channel);
    }

    private void acquireCpuLock(long remainingMs) {
        PowerManager power = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (power == null) {
            return;
        }
        if (cpuLock == null || !cpuLock.isHeld()) {
            cpuLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "studyy:test-timer");
            cpuLock.setReferenceCounted(false);
        }
        try {
            cpuLock.acquire(Math.max(1000L, remainingMs + 60_000L));
        } catch (RuntimeException e) {
            Log.w(TAG, "Không giữ được partial wake lock cho TestTimeService", e);
        }
    }

    private void releaseCpuLock() {
        if (cpuLock != null && cpuLock.isHeld()) {
            try {
                cpuLock.release();
            } catch (RuntimeException e) {
                Log.w(TAG, "Lỗi nhả partial wake lock", e);
            }
        }
        cpuLock = null;
    }
}
