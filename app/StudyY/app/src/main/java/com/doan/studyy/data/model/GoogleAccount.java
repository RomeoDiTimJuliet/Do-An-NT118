package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.utils.JsonUtils;

import org.json.JSONObject;

/**
 * Tai khoan Google da duoc backend xac minh.
 *
 * <p>Dung de hien thi o man hinh lien ket so dien thoai: ten, email va anh
 * dai dien lay tu Google nen nguoi dung thay ngay minh dang dang nhap bang
 * tai khoan nao.
 */
public final class GoogleAccount {

    private final long userId;
    @Nullable private final String fullName;
    @Nullable private final String email;
    @Nullable private final String phoneNumber;
    @Nullable private final String avatarUrl;

    public GoogleAccount(
            long userId,
            @Nullable String fullName,
            @Nullable String email,
            @Nullable String phoneNumber,
            @Nullable String avatarUrl
    ) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.avatarUrl = avatarUrl;
    }

    @NonNull
    public static GoogleAccount fromJson(@NonNull JSONObject json) {
        return new GoogleAccount(
                JsonUtils.optLong(json, "userId", 0L),
                JsonUtils.optStringOrNull(json, "fullName"),
                JsonUtils.optStringOrNull(json, "email"),
                JsonUtils.optStringOrNull(json, "phoneNumber"),
                JsonUtils.optStringOrNull(json, "avatarUrl")
        );
    }

    public long getUserId() {
        return userId;
    }

    @Nullable
    public String getFullName() {
        return fullName;
    }

    @Nullable
    public String getEmail() {
        return email;
    }

    /** Null khi tai khoan Google chua lien ket so dien thoai. */
    @Nullable
    public String getPhoneNumber() {
        return phoneNumber;
    }

    @Nullable
    public String getAvatarUrl() {
        return avatarUrl;
    }

    @NonNull
    @Override
    public String toString() {
        return "GoogleAccount{userId=" + userId
                + ", email='" + email + '\''
                + ", phoneNumber='" + phoneNumber + '\''
                + '}';
    }
}
