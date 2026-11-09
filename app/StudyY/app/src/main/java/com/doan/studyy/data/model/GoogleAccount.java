package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Tai khoan Google da duoc backend xac minh.
 *
 * <p>Dung de hien thi o man hinh lien ket so dien thoai: ten, email va anh
 * dai dien lay tu Google nen nguoi dung thay ngay minh dang dang nhap bang
 * tai khoan nao.
 */
public final class GoogleAccount {

    @SerializedName("userId")
    private long userId;

    @SerializedName("fullName")
    @Nullable
    private String fullName;

    @SerializedName("email")
    @Nullable
    private String email;

    @SerializedName("phoneNumber")
    @Nullable
    private String phoneNumber;

    @SerializedName("avatarUrl")
    @Nullable
    private String avatarUrl;

    /** Gson can constructor rong. */
    public GoogleAccount() {
    }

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
