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
 * Giu phien hoc ngoai app song khi man hinh tat.
 *
 * <h3>Vi sao can mot foreground service</h3>
 * <p>Khi man hinh tat, activity bi day xuong background va tien trinh co
 * the bi he thong dong bang. Luc do cam bien khong con duoc doc va heartbeat
 * dung chay. Foreground service + {@code PARTIAL_WAKE_LOCK} giu tien trinh
 * song, nen cam bien va heartbeat tiep tuc chay du man hinh tat.
 *
 * <h3>Khong phai service "chay mai"</h3>
 * <p>Service chi song trong luc con phien hoc dang mo. Man hinh nao cung goi
 * {@link #start(Context)} khi thay phien chua ket thuc va
 * {@link #stop(Context)} khi phien ket thuc hoac nguoi dung thoat luong.
 */
public final class StudyTrackingService extends Service {

    private static final String TAG = "StudyTracking";

    private static final String CHANNEL_ID = "studyy_study_tracking";
    private static final String CHECKPOINT_CHANNEL_ID = "studyy_study_checkpoints";
    private static final int NOTIFICATION_ID = 0x5701;

    public static final String ACTION_START = "com.doan.studyy.action.STUDY_TRACKING_START";

    /**
     * Service dang song (hoac dang duoc yeu cau khoi dong).
     *
     * <p>Static vi {@code StudyFragment} goi {@link #start(Context)} moi lan
     * LiveData phat: khong the {@code startForegroundService} lap lai moi giay.
     */
    private static volatile boolean running;

    /**
     * Instance dang song, de {@code onDestroy} cua mot instance cu khong xoa
     * trang thai cua instance moi (Android co the dispatch destroy cham hon
     * mot lenh start moi).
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
     * Doi khoa man hinh theo trang thai phien.
     *
     * <p>Chi giu khoa khi phien dang {@code STUDYING}: do la luc nguoi dung da
     * dat may xuong. Giu khoa ca luc cho ({@code WAITING}) hay tam dung se lam
     * man hinh tat bat ngo.
     */
    private final Observer<StudySession> sessionObserver = session -> {

        updateProximityLock(session != null && session.getStatus().isCounting());

        // Phien da dong o server (nguoi dung bam ket thuc, hoac job quet dong
        // vi app chet): khong con gi de dem. Tu dung o day thay vi tin vao
        // Fragment — man hinh co the dang tat hoac da bi huy, va mot service
        // con giu cam bien + wake lock se lam man hinh tiep tuc tat bat thuong.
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
     * Bat dau theo doi. Goi khi phien {@code OUTSIDE_STUDY} con mo.
     *
     * <p>Goi tu main thread khi app dang hien (nguoi dung vua bam nut) — dung
     * dieu kien de khoi dong foreground service tren Android 12+. Goi tu
     * background thi bi chan va duoc bo qua: cam bien van chay khi app con
     * hien, chi mat phan "man hinh tat van tinh".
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
            Log.w(TAG, "khong khoi dong duoc foreground service", e);
        }
    }

    /**
     * Dung theo doi khi phien ket thuc hoac nguoi dung thoat han luong.
     *
     * <p>Dung {@code stopService} chu khong gui intent: neu service dang chay,
     * he thong goi {@code onDestroy} ngay; neu no khong chay thi khong lam gi.
     *
     * <p>Khong dung {@code startForegroundService} cho lenh dung: Android bat
     * service da khoi dong bang {@code startForegroundService} phai goi
     * {@code startForeground} trong 5 giay, neu khong se nem
     * {@code RemoteServiceException}. Lenh dung khong co gi de hien thi.
     */
    public static void stop(@NonNull Context context) {

        if (!running) {
            return;
        }
        running = false;

        try {
            context.stopService(new Intent(context, StudyTrackingService.class));
        } catch (RuntimeException e) {
            Log.w(TAG, "khong dung duoc service", e);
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
            // Khong vao duoc foreground: khong the chay tiep. Android da arm
            // han 5 giay ke tu startForegroundService, va khong goi
            // startForeground se nem ForegroundServiceDidNotStartInTimeException
            // o chuong trinh chinh sau vai giay. Dung ngay thay vi chay mu.
            return START_NOT_STICKY;
        }

        acquireCpuLock();
        StudySensorCoordinator.get().start(this);
        observeSession();
        nextCheckpointSeconds = 0L;
        checkpointSessionId = Long.MIN_VALUE;
        observeCheckpoints();
        StudyDnd.enter(this);

        // Khong START_STICKY: neu he thong kill service thi phien da bi server
        // dong sau 2 phut khong heartbeat, khoi dong lai chi tao trang thai mo ho.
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
     * Nguoi dung vuot app khoi danh sach gan day: dung theo doi.
     *
     * <p>Khong co ham nay thi service + wake lock + cam bien song theo tien
     * trinh, va man hinh van tat moi khi che cam bien du nguoi dung da roi app.
     */
    @Override
    public void onTaskRemoved(@Nullable Intent rootIntent) {
        teardown();
        super.onTaskRemoved(rootIntent);
    }

    /** Dung moi thu mot lan, an toan khi goi nhieu lan. */
    private void teardown() {

        // Instance cu bi huy sau khi instance moi da start: khong duoc xoa
        // trang thai dung chung cua instance moi.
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
                Log.w(TAG, "loi tat foreground", e);
            }
        }

        if (isCurrent) {
            stopSelf();
        }
    }

    // ------------------------------------------------------------ foreground

    /**
     * Vao foreground.
     *
     * @return true khi da vao duoc; false thi service phai dung ngay (xem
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
            // Khong vao duoc foreground (thieu quyen, OEM chan, thong bao
            // khong hop le). Android da arm han 5 giay tu
            // startForegroundService: khong goi duoc startForeground thi ca
            // tien trinh se bi nem ForegroundServiceDidNotStartInTimeException.
            // Dung gon thay vi chay mu.
            Log.w(TAG, "khong vao duoc foreground, dung service", e);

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
     * Theo doi trang thai phien de giu khoa "tat man hinh khi bi che" dung luc.
     *
     * <p>Dung {@code observeForever}: service khong co lifecycle, va vong doi
     * cua no chinh la vong doi cua phien hoc.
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
     * Giu CPU thuc de cam bien va heartbeat chay khi man hinh tat.
     *
     * <p>Day la khoa **quan trong nhat**: thieu no thi tien trinh bi dong bang
     * khi man hinh tat va ca tinh nang ngung hoat dong.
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
                Log.w(TAG, "khong giu duoc partial wake lock", e);
            }
        }
    }

    /**
     * Bat/tat khoa man hinh.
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
            Log.i(TAG, "khong tat man hinh bang proximity wake lock; dung fallback giam sang cua so");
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
                Log.d(TAG, "nha khoa tat man hinh khi bi che");
            } catch (RuntimeException e) {
                Log.w(TAG, "loi nha proximity wake lock", e);
            }
        }
        proximityLock = null;
    }

    private void releaseLocks() {

        if (cpuLock != null && cpuLock.isHeld()) {
            try {
                cpuLock.release();
            } catch (RuntimeException e) {
                Log.w(TAG, "loi nha partial wake lock", e);
            }
        }
        cpuLock = null;

        releaseProximityLock();
    }

    /** Dung cho test/chan doan: service nay co dang giu khoa khong. */
    boolean holdsCpuLock() {
        return cpuLock != null && cpuLock.isHeld();
    }

    /** Dung cho test: dat lai co "dang chay" giua cac test. */
    static void resetRunningForTest(boolean value) {
        running = value;
    }
}
