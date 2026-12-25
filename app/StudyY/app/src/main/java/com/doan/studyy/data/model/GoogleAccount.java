package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Tài khoản Google đã được backend xác minh.
 *
 * <p>Dùng để hiển thị ở màn hình liên kết số điện thoại: tên, email và ảnh
 * đại diện lấy từ Google nên người dùng thấy ngay mình đang đăng nhập bằng
 * tài khoản nào.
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

    /** Gson cần constructor rỗng. */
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

    /** Null khi tài khoản Google chưa liên kết số điện thoại. */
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
