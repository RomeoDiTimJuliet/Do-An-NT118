package com.doan.studyy.features.notifications.tracking;

import android.util.Log;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.local.pref.SessionManager;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.concurrent.TimeUnit;

/** Gắn / gỡ token FCM của máy này với tài khoản đang đăng nhập (để server biết gửi thông báo cho ai). */
public final class DeviceRegistrar {

    private static final String TAG = "DeviceRegistrar";

    private DeviceRegistrar() {
    }

    /** Gọi sau khi đăng nhập / mở app / khi FCM đổi token. Không làm gì nếu chưa đăng nhập. */
    public static void register() {
        if (!SessionManager.get().isLoggedIn()) {
            return;
        }
        new Thread(() -> {
            try {
                String token = Tasks.await(FirebaseMessaging.getInstance().getToken(), 10, TimeUnit.SECONDS);
                send(token);
            } catch (Exception e) {
                Log.w(TAG, "Không lấy được token FCM: " + e.getClass().getSimpleName());
            }
        }, "fcm-register").start();
    }

    public static void register(@NonNull String token) {
        if (!SessionManager.get().isLoggedIn()) {
            return;
        }
        new Thread(() -> send(token), "fcm-register").start();
    }

    /** Chạy ở luồng nền, TRƯỚC khi xoá phiên đăng nhập (cần token truy cập còn hiệu lực). */
    public static void unregisterBlocking() {
        try {
            String token = Tasks.await(FirebaseMessaging.getInstance().getToken(), 5, TimeUnit.SECONDS);
            ApiClient.get().api().unregisterDevice(token).execute();
        } catch (Exception e) {
            Log.w(TAG, "Không gỡ được token FCM: " + e.getClass().getSimpleName());
        }
    }

    private static void send(@NonNull String token) {
        try {
            ApiClient.get().api().registerDevice(token).execute();
        } catch (ApiException e) {
            Log.w(TAG, "Đăng ký thiết bị lỗi: " + e.getUserMessage());
        }
    }
}
