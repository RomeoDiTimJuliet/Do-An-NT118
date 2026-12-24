package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/**
 * Body của {@code POST /auth/register}.
 *
 * <p>{@code email} là BẮT BUỘC từ backend v0.6: nó vừa là định danh đăng nhập
 * thứ hai, vừa để hiển thị. Email không được xác minh bằng OTP (hệ thống
 * không cấu hình SMTP), nhưng thiếu nó thì backend trả 400.
 */
public final class RegisterBody {

    @SerializedName("lastName")
    @NonNull
    private final String lastName;

    @SerializedName("firstName")
    @NonNull
    private final String firstName;

    @SerializedName("phoneNumber")
    @NonNull
    private final String phoneNumber;

    @SerializedName("email")
    @NonNull
    private final String email;

    @SerializedName("password")
    @NonNull
    private final String password;

    @SerializedName("confirmPassword")
    @NonNull
    private final String confirmPassword;

    @SerializedName("acceptedTerms")
    private final boolean acceptedTerms;

    public RegisterBody(
            @NonNull String lastName,
            @NonNull String firstName,
            @NonNull String phoneNumber,
            @NonNull String email,
            @NonNull String password,
            @NonNull String confirmPassword,
            boolean acceptedTerms
    ) {
        this.lastName = lastName;
        this.firstName = firstName;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.password = password;
        this.confirmPassword = confirmPassword;
        this.acceptedTerms = acceptedTerms;
    }
}
