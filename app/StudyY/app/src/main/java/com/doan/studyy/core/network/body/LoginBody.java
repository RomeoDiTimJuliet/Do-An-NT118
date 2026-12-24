package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body của {@code POST /auth/login}.
 *
 * <p>Backend chấp nhận <strong>số điện thoại hoặc email</strong> ở cùng một endpoint:
 * <ul>
 *   <li>{@code {"phoneNumber":"0901234567","password":"..."}}</li>
 *   <li>{@code {"email":"an@example.com","password":"..."}}</li>
 * </ul>
 *
 * <p>Chỉ một trong hai trường được gửi; trường còn lại là {@code null} nên
 * Gson bỏ hẳn khỏi JSON (xem {@code GsonFactory}). Gửi cả hai thì backend
 * ưu tiên {@code email}.
 */
public final class LoginBody {

    @SerializedName("phoneNumber")
    @Nullable
    private final String phoneNumber;

    @SerializedName("email")
    @Nullable
    private final String email;

    @SerializedName("password")
    @NonNull
    private final String password;

    private LoginBody(@Nullable String phoneNumber, @Nullable String email, @NonNull String password) {
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.password = password;
    }

    /** Đăng nhập bằng số điện thoại. */
    @NonNull
    public static LoginBody byPhone(@NonNull String phoneNumber, @NonNull String password) {
        return new LoginBody(phoneNumber, null, password);
    }

    /** Đăng nhập bằng email. */
    @NonNull
    public static LoginBody byEmail(@NonNull String email, @NonNull String password) {
        return new LoginBody(null, email, password);
    }
}
