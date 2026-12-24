package com.doan.studyy.features.study.tracking;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Observer;

import com.doan.studyy.MainActivity;
import com.doan.studyy.R;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.notifications.tracking.StudyDnd;
import com.doan.studyy.features.study.data.StudySessionController;
import com.doan.studyy.features.study.sensor.StudySensorCoordinator;
import com.doan.studyy.features.notifications.data.NotificationPrefs;

/**
 * Giữ phiên học ngoài app sống khi màn hình tắt.
 *
 * <h3>Vì sao cần một foreground service</h3>
 * <p>Khi màn hình tắt, activity bị đẩy xuống background và tiến trình có
 * thể bị hệ thống đóng băng. Lúc đó cảm biến không còn được đọc và heartbeat
 * dừng chạy. Foreground service + {@code PARTIAL_WAKE_LOCK} giữ tiến trình
 * sống, nên cảm biến và heartbeat tiếp tục chạy dù màn hình tắt.
 *
 * <h3>Không phải service "chạy mãi"</h3>
 * <p>Service chỉ sống trong lúc còn phiên học đang mở. Màn hình nào cũng gọi
 * {@link #start(Context)} khi thấy phiên chưa kết thúc và
 * {@link #stop(Context)} khi phiên kết thúc hoặc người dùng thoát luồng.
 */
public final class StudyTrackingService extends Service {

    private static final String TAG = "StudyTracking";

    private static final String CHANNEL_ID = "studyy_study_tracking";
    private static final String CHECKPOINT_CHANNEL_ID = "studyy_study_checkpoints";
    private static final int NOTIFICATION_ID = 0x5701;

    public static final String ACTION_START = "com.doan.studyy.action.STUDY_TRACKING_START";

    /**
     * Service đang sống (hoặc đang được yêu cầu khởi động).
     *
     * <p>Static vì {@code StudyFragment} gọi {@link #start(Context)} mỗi lần
     * LiveData phát: không thể {@code startForegroundService} lặp lại mỗi giây.
     */
    private static volatile boolean running;

    /**
     * Instance đang sống, để {@code onDestroy} của một instance cũ không xóa
     * trạng thái của instance mới (Android có thể dispatch destroy chậm hơn
     * một lệnh start mới).
     */
    @Nullable private static volatile StudyTrackingService current;

    @Nullable private PowerManager.WakeLock cpuLock;
    @Nullable private PowerManager.WakeLock proximityLock;
    private boolean foregroundStarted;
    private boolean observingSession;
    private long nextCheckpointSeconds;
    private long checkpointSessionId = Long.MIN_VALUE;
    private boolean observingCheckpoints;

    /**
     * Đổi khóa màn hình theo trạng thái phiên.
     *
     * <p>Chỉ giữ khóa khi phiên đang {@code STUDYING}: đó là lúc người dùng đã
     * đặt máy xuống. Giữ khóa cả lúc chờ ({@code WAITING}) hay tạm dừng sẽ làm
     * màn hình tắt bất ngờ.
     */
    private final Observer<StudySession> sessionObserver = session -> {

        updateProximityLock(session != null && session.getStatus().isCounting());

        // Phiên đã đóng ở server (người dùng bấm kết thúc, hoặc job quét đóng
        // vì app chết): không còn gì để đếm. Tự dừng ở đây thay vì tin vào
        // Fragment — màn hình có thể đang tắt hoặc đã bị hủy, và một service
        // còn giữ cảm biến + wake lock sẽ làm màn hình tiếp tục tắt bất thường.
        if (session != null && session.isFinished()) {
            teardown();
        } else if (session != null && session.isCounting()) {
            if (checkpointSessionId != session.getSessionId()) {
                checkpointSessionId = session.getSessionId();
                nextCheckpointSeconds = 0L;
            }
        }
    };

    /**
     * Bắt đầu theo dõi. Gọi khi phiên {@code OUTSIDE_STUDY} còn mở.
     *
     * <p>Gọi từ main thread khi app đang hiện (người dùng vừa bấm nút) — đúng
     * điều kiện để khởi động foreground service trên Android 12+. Gọi từ
     * background thì bị chặn và được bỏ qua: cảm biến vẫn chạy khi app còn
     * hiện, chỉ mất phần "màn hình tắt vẫn tính".
     */
    public static void start(@NonNull Context context) {

        if (running) {
            return;
        }
        running = true;

        Intent intent = new Intent(context, StudyTrackingService.class)
                .setAction(ACTION_START);

        try {
            ContextCompat.startForegroundService(context, intent);
        } catch (RuntimeException e) {
            running = false;
            Log.w(TAG, "không khởi động được foreground service", e);
        }
    }

    /**
     * Dừng theo dõi khi phiên kết thúc hoặc người dùng thoát hẳn luồng.
     *
     * <p>Dùng {@code stopService} chứ không gửi intent: nếu service đang chạy,
     * hệ thống gọi {@code onDestroy} ngay; nếu nó không chạy thì không làm gì.
     *
     * <p>Không dùng {@code startForegroundService} cho lệnh dừng: Android bắt
     * service đã khởi động bằng {@code startForegroundService} phải gọi
     * {@code startForeground} trong 5 giây, nếu không sẽ ném
     * {@code RemoteServiceException}. Lệnh dừng không có gì để hiển thị.
     */
    public static void stop(@NonNull Context context) {

        if (!running) {
            return;
        }
        running = false;

        try {
            context.stopService(new Intent(context, StudyTrackingService.class));
        } catch (RuntimeException e) {
            Log.w(TAG, "không dừng được service", e);
        }
    }

    /** Đang có phiên tự học ngoài app (dùng để chặn thông báo khi bật "Không làm phiền khi tự học"). */
    public static boolean isRunning() {
        return running;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        current = this;
        createChannel(this);
    }

    @Override
    public int onStartCommand(@Nullable Intent intent, int flags, int startId) {

        running = true;

        if (!startForegroundCompat(startId)) {
            // Không vào được foreground: không thể chạy tiếp. Android đã arm
            // hạn 5 giây kể từ startForegroundService, và không gọi
            // startForeground sẽ ném ForegroundServiceDidNotStartInTimeException
            // ở chương trình chính sau vài giây. Dừng ngay thay vì chạy mù.
            return START_NOT_STICKY;
        }

        acquireCpuLock();
        StudySensorCoordinator.get().start(this);
        observeSession();
        nextCheckpointSeconds = 0L;
        checkpointSessionId = Long.MIN_VALUE;
        observeCheckpoints();
        StudyDnd.enter(this);

        // Không START_STICKY: nếu hệ thống kill service thì phiên đã bị server
        // đóng sau 2 phút không heartbeat, khởi động lại chỉ tạo trạng thái mơ hồ.
        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(@NonNull Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        teardown();
        super.onDestroy();
    }

    /**
     * Người dùng vuốt app khỏi danh sách gần đây: dừng theo dõi.
     *
     * <p>Không có hàm này thì service + wake lock + cảm biến sống theo tiến
     * trình, và màn hình vẫn tắt mỗi khi che cảm biến dù người dùng đã rời app.
     */
    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        teardown();
        super.onTaskRemoved(rootIntent);
    }

    /** Dừng mọi thứ một lần, an toàn khi gọi nhiều lần. */
    private void teardown() {

        // Instance cũ bị hủy sau khi instance mới đã start: không được xóa
        // trạng thái dùng chung của instance mới.
        boolean isCurrent = (current == this);
        if (isCurrent) {
            current = null;
            running = false;
        }

        stopObservingSession();
        StudySensorCoordinator.get().stop();
        releaseLocks();
        StudyDnd.exit(this);

        if (foregroundStarted) {
            foregroundStarted = false;
            try {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
            } catch (RuntimeException e) {
                Log.w(TAG, "lỗi tắt foreground", e);
            }
        }

        if (isCurrent) {
            stopSelf();
        }
    }

    // ------------------------------------------------------------ foreground

    /**
     * Vào foreground.
     *
     * @return true khi đã vào được; false thì service phải dừng ngay (xem
     *         {@link #onStartCommand}).
     */
    private boolean startForegroundCompat(int startId) {

        if (foregroundStarted) {
            return true;
        }

        Notification notification = buildNotification();

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                );
            } else {
                ServiceCompat.startForeground(
                        this, NOTIFICATION_ID, notification, 0);
            }
            foregroundStarted = true;
            return true;
        } catch (RuntimeException e) {
            // Không vào được foreground (thiếu quyền, OEM chặn, thông báo
            // không hợp lệ). Android đã arm hạn 5 giây từ
            // startForegroundService: không gọi được startForeground thì cả
            // tiến trình sẽ bị ném ForegroundServiceDidNotStartInTimeException.
            // Dừng gọn thay vì chạy mù.
            Log.w(TAG, "không vào được foreground, dừng service", e);

            if (current == this) {
                current = null;
                running = false;
            }
            stopSelf(startId);
            return false;
        }
    }

    // ------------------------------------------------------------- session

    /**
     * Theo dõi trạng thái phiên để giữ khóa "tắt màn hình khi bị che" đúng lúc.
     *
     * <p>Dùng {@code observeForever}: service không có lifecycle, và vòng đời
     * của nó chính là vòng đời của phiên học.
     */
    private void observeSession() {
        if (observingSession) {
            return;
        }
        observingSession = true;
        StudySessionController.get().getSession().observeForever(sessionObserver);
    }

    private void stopObservingSession() {
        if (!observingSession) {
            return;
        }
        observingSession = false;
        StudySessionController.get().getSession().removeObserver(sessionObserver);
        if (observingCheckpoints) {
            observingCheckpoints = false;
            StudySessionController.get().getDisplaySeconds().removeObserver(checkpointObserver);
        }
        updateProximityLock(false);
    }

    private Notification buildNotification() {

        PendingIntent open = PendingIntent.getActivity(
                this,
                0,
                new Intent(this, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_studyy_timer)
                .setContentTitle(getString(R.string.notif_study_tracking_title))
                .setContentText(getString(R.string.notif_study_tracking_text))
                .setContentIntent(open)
                .setOngoing(true)
                .setSilent(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .build();
    }

    private final Observer<Long> checkpointObserver = seconds -> {
        StudySession session = StudySessionController.get().currentSession();
        if (session != null && session.isCounting() && seconds != null) {
            maybeCheckpoint(session, seconds);
        }
    };

    private void observeCheckpoints() {
        if (observingCheckpoints) {
            return;
        }
        observingCheckpoints = true;
        StudySessionController.get().getDisplaySeconds().observeForever(checkpointObserver);
    }

    private void maybeCheckpoint(@NonNull StudySession session, long seconds) {
        int minutes = NotificationPrefs.studyCheckpointMinutes(this);
        if (minutes <= 0) {
            return;
        }
        long interval = minutes * 60L;
        if (nextCheckpointSeconds == 0L) {
            nextCheckpointSeconds = interval;
        }
        if (seconds < nextCheckpointSeconds) {
            return;
        }
        nextCheckpointSeconds = ((seconds / interval) + 1L) * interval;
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            try {
                PendingIntent open = PendingIntent.getActivity(
                        this, 1, new Intent(this, MainActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                // Each checkpoint gets its own notification ID so every interval
                // can alert again; reusing one ID with ONLY_ALERT_ONCE would mute
                // all reminders after the first notification.
                int notificationId = NOTIFICATION_ID + 1
                        + (int) Math.min(Integer.MAX_VALUE - NOTIFICATION_ID - 1,
                        seconds / interval);
                manager.notify(notificationId, new NotificationCompat.Builder(
                                this, CHECKPOINT_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_studyy_timer)
                        .setContentTitle("Đang học ngoài app")
                        .setContentText("Bạn đã học được " + (seconds / 60L) + " phút.")
                        .setContentIntent(open)
                        .setSilent(!NotificationPrefs.studyCheckpointSound(this))
                        .setAutoCancel(true)
                        .build());
            } catch (SecurityException ignored) {
                // Android 13+: notification permission may be denied.
            }
        }
    }

    static void createChannel(@NonNull Context context) {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }

        NotificationManager manager =
                context.getSystemService(NotificationManager.class);

        if (manager == null) {
            return;
        }

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_study_tracking_channel),
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription(
                context.getString(R.string.notif_study_tracking_channel_desc));
        channel.setShowBadge(false);

        manager.createNotificationChannel(channel);

        NotificationChannel checkpoint = new NotificationChannel(
                CHECKPOINT_CHANNEL_ID,
                "Nhắc thời gian học",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        checkpoint.setDescription("Thông báo kèm âm thanh theo chu kỳ khi học ngoài app.");
        checkpoint.setSound(
                android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION),
                new android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                        .build()
        );
        manager.createNotificationChannel(checkpoint);
    }

    // --------------------------------------------------------------- locks

    /**
     * Giữ CPU thức để cảm biến và heartbeat chạy khi màn hình tắt.
     *
     * <p>Đây là khóa **quan trọng nhất**: thiếu nó thì tiến trình bị đóng băng
     * khi màn hình tắt và cả tính năng ngừng hoạt động.
     */
    private void acquireCpuLock() {

        PowerManager power =
                (PowerManager) getSystemService(Context.POWER_SERVICE);

        if (power == null) {
            return;
        }

        if (cpuLock == null || !cpuLock.isHeld()) {
            cpuLock = power.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK, "studyy:study-tracking");
            cpuLock.setReferenceCounted(false);
            try {
                cpuLock.acquire();
            } catch (RuntimeException e) {
                Log.w(TAG, "không giữ được partial wake lock", e);
            }
        }
    }

    /**
     * Bật/tắt khóa màn hình.
     *
     * <p>Do not use PROXIMITY_SCREEN_OFF_WAKE_LOCK on any device. Several
     * OEMs freeze sensor callbacks when proximity turns the display off;
     * the portable behavior is to keep the foreground service alive and
     * let StudyFragment dim only its own window.
     */
    private void updateProximityLock(boolean want) {

        // Do not use PROXIMITY_SCREEN_OFF_WAKE_LOCK on any device. Several
        // OEMs freeze sensor callbacks when proximity turns the display off;
        // the portable behavior is to keep the foreground service alive and
        // let StudyFragment dim only its own window.
        if (want) {
            Log.i(TAG, "không tắt màn hình bằng proximity wake lock; dùng fallback giảm sáng cửa sổ");
        }
        releaseProximityLock();
    }

    /**
     * Whether the OEM is known to freeze foreground sensor callbacks after
     * acquiring {@link PowerManager#PROXIMITY_SCREEN_OFF_WAKE_LOCK}.
     */
    static boolean isProximityScreenOffWakeLockSafe() {
        return false;
    }

    private void releaseProximityLock() {

        if (proximityLock == null) {
            return;
        }

        if (proximityLock.isHeld()) {
            try {
                proximityLock.release();
                Log.d(TAG, "nhả khóa tắt màn hình khi bị che");
            } catch (RuntimeException e) {
                Log.w(TAG, "lỗi nhả proximity wake lock", e);
            }
        }
        proximityLock = null;
    }

    private void releaseLocks() {

        if (cpuLock != null && cpuLock.isHeld()) {
            try {
                cpuLock.release();
            } catch (RuntimeException e) {
                Log.w(TAG, "lỗi nhả partial wake lock", e);
            }
        }
        cpuLock = null;

        releaseProximityLock();
    }

    /** Dùng cho test/chẩn đoán: service này có đang giữ khóa không. */
    boolean holdsCpuLock() {
        return cpuLock != null && cpuLock.isHeld();
    }

    /** Dùng cho test: đặt lại cờ "đang chạy" giữa các test. */
    static void resetRunningForTest(boolean value) {
        running = value;
    }
}
