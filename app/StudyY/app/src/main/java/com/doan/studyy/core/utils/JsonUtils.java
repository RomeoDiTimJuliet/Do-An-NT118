package com.doan.studyy.core.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Trợ giúp đọc JSON an toàn.
 *
 * <p>{@code org.json} ném {@code JSONException} khi thiếu field bắt buộc và trả
 * {@code null} khi field tồn tại nhưng mang giá trị null. Backend StudyY có vài
 * field có thể null thật (ví dụ {@code email} với tài khoản đăng nhập bằng số
 * điện thoại), nên các hàm ở đây phân biệt rõ hai trường hợp đó.
 */
public final class JsonUtils {

    private JsonUtils() {
        throw new AssertionError("No instance for JsonUtils");
    }

    /** Chuỗi hoặc null nếu field vắng mặt / mang giá trị null. */
    @Nullable
    public static String optStringOrNull(@NonNull JSONObject json, @NonNull String key) {
        if (!json.has(key) || json.isNull(key)) {
            return null;
        }
        String value = json.optString(key, null);
        return value == null || value.isEmpty() ? null : value;
    }

    /** Chuỗi, trả về {@code fallback} khi vắng mặt hoặc null. */
    @NonNull
    public static String optString(@NonNull JSONObject json, @NonNull String key, @NonNull String fallback) {
        String value = optStringOrNull(json, key);
        return value == null ? fallback : value;
    }

    public static long optLong(@NonNull JSONObject json, @NonNull String key, long fallback) {
        return json.has(key) && !json.isNull(key) ? json.optLong(key, fallback) : fallback;
    }

    @Nullable
    public static Long optLongOrNull(@NonNull JSONObject json, @NonNull String key) {
        return json.has(key) && !json.isNull(key) ? json.optLong(key, 0L) : null;
    }

    public static int optInt(@NonNull JSONObject json, @NonNull String key, int fallback) {
        return json.has(key) && !json.isNull(key) ? json.optInt(key, fallback) : fallback;
    }

    public static boolean optBoolean(@NonNull JSONObject json, @NonNull String key, boolean fallback) {
        return json.has(key) && !json.isNull(key) ? json.optBoolean(key, fallback) : fallback;
    }

    /** Object con, hoặc null nếu vắng mặt / null. */
    @Nullable
    public static JSONObject optObject(@NonNull JSONObject json, @NonNull String key) {
        return json.has(key) && !json.isNull(key) ? json.optJSONObject(key) : null;
    }

    /** Mảng chuỗi; mảng rỗng nếu vắng mặt. */
    @NonNull
    public static List<String> optStringList(@NonNull JSONObject json, @NonNull String key) {
        JSONArray array = json.has(key) && !json.isNull(key) ? json.optJSONArray(key) : null;
        if (array == null || array.length() == 0) {
            return Collections.emptyList();
        }
        List<String> values = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            String value = array.optString(i, null);
            if (value != null) {
                values.add(value);
            }
        }
        return Collections.unmodifiableList(values);
    }
}
