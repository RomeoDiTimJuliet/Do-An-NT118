package com.doan.studyy.features.notifications.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.util.ArrayList;
import java.util.List;

/**
 * Danh sách thông báo hiện ở màn "Thông báo" (lưu trên máy, tối đa {@value #MAX} cái mới nhất).
 * Mỗi mục có một khoá: thêm lại cùng khoá thì thay thế (số người trong phòng đổi), gỡ theo khoá
 * khi phòng hết người hoặc tin bị thu hồi.
 */
public final class NotificationHistory {

    public static final int MAX = 50;

    public static final class Entry {
        public String key;
        public String kind;
        public long groupId;
        public String title;
        public String body;
        public long timeMillis;
    }

    private static final String PREFS = "studyy_notification_history";
    private static final String KEY = "entries";
    private static final Object LOCK = new Object();
    private static final Gson GSON = new Gson();

    private NotificationHistory() {
    }

    public static void put(@NonNull Context context, @NonNull Entry entry) {
        synchronized (LOCK) {
            List<Entry> all = read(context);
            all.removeIf(e -> e.key.equals(entry.key));
            all.add(0, entry);
            while (all.size() > MAX) {
                all.remove(all.size() - 1);
            }
            write(context, all);
        }
    }

    public static void remove(@NonNull Context context, @NonNull String key) {
        synchronized (LOCK) {
            List<Entry> all = read(context);
            if (all.removeIf(e -> e.key.equals(key))) {
                write(context, all);
            }
        }
    }

    @NonNull
    public static List<Entry> all(@NonNull Context context) {
        synchronized (LOCK) {
            return read(context);
        }
    }

    public static void clear(@NonNull Context context) {
        synchronized (LOCK) {
            prefs(context).edit().remove(KEY).apply();
        }
    }

    @NonNull
    private static List<Entry> read(@NonNull Context context) {
        String raw = prefs(context).getString(KEY, null);
        if (raw == null || raw.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            List<Entry> parsed = GSON.fromJson(raw, new TypeToken<List<Entry>>() { }.getType());
            return parsed == null ? new ArrayList<>() : new ArrayList<>(parsed);
        } catch (RuntimeException e) {
            return new ArrayList<>();
        }
    }

    private static void write(@NonNull Context context, @NonNull List<Entry> all) {
        prefs(context).edit().putString(KEY, GSON.toJson(all)).apply();
    }

    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
