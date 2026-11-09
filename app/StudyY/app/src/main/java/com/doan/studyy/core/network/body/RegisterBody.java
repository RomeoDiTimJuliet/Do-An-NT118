package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code POST /auth/register}.
 *
 * <p>{@code email} la BAT BUOC tu backend v0.6: no vua la dinh danh dang nhap
 * thu hai, vua de hien thi. Email khong duoc xac minh bang OTP (he thong
 * khong cau hinh SMTP), nhung thieu no thi backend tra 400.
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
