package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code POST /auth/login}.
 *
 * <p>Backend chap nhan **so dien thoai hoac email** o cung mot endpoint:
 * <ul>
 *   <li>{@code {"phoneNumber":"0901234567","password":"..."}}</li>
 *   <li>{@code {"email":"an@example.com","password":"..."}}</li>
 * </ul>
 *
 * <p>Chi mot trong hai truong duoc gui; truong con lai la {@code null} nen
 * Gson bo han khoi JSON (xem {@code GsonFactory}). Gui ca hai thi backend
 * uu tien {@code email}.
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

    /** Dang nhap bang so dien thoai. */
    @NonNull
    public static LoginBody byPhone(@NonNull String phoneNumber, @NonNull String password) {
        return new LoginBody(phoneNumber, null, password);
    }

    /** Dang nhap bang email. */
    @NonNull
    public static LoginBody byEmail(@NonNull String email, @NonNull String password) {
        return new LoginBody(null, email, password);
    }
}
