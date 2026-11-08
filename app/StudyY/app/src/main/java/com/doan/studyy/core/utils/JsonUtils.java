package com.doan.studyy.core.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tro giup doc JSON an toan.
 *
 * <p>{@code org.json} nem {@code JSONException} khi thieu field bat buoc va tra
 * {@code null} khi field ton tai nhung mang gia tri null. Backend StudyY co vai
 * field co the null that (vi du {@code email} voi tai khoan dang nhap bang so
 * dien thoai), nen cac ham o day phan biet ro hai truong hop do.
 */
public final class JsonUtils {

    private JsonUtils() {
        throw new AssertionError("No instance for JsonUtils");
    }

    /** Chuoi hoac null neu field vang mat / mang gia tri null. */
    @Nullable
    public static String optStringOrNull(@NonNull JSONObject json, @NonNull String key) {
        if (!json.has(key) || json.isNull(key)) {
            return null;
        }
        String value = json.optString(key, null);
        return value == null || value.isEmpty() ? null : value;
    }

    /** Chuoi, tra ve {@code fallback} khi vang mat hoac null. */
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

    /** Object con, hoac null neu vang mat / null. */
    @Nullable
    public static JSONObject optObject(@NonNull JSONObject json, @NonNull String key) {
        return json.has(key) && !json.isNull(key) ? json.optJSONObject(key) : null;
    }

    /** Mang chuoi; mang rong neu vang mat. */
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
