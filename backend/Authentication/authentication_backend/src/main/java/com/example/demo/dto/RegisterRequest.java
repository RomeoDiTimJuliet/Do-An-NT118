package com.example.demo.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Yeu cau dang ky tai khoan.
 *
 * <p>Email la BAT BUOC va la mot dinh danh dang nhap: nguoi dung co the
 * dang nhap bang so dien thoai hoac bang email. Email duoc luu o dang
 * chu thuong de so sanh khong phan biet hoa/thuong.
 *
 * <p>Email KHONG duoc xac minh bang OTP (he thong khong cau hinh SMTP).
 * Vi vay email chi dung de dang nhap va hien thi; viec dat lai mat khau
 * van phai qua ma TOTP / ma khoi phuc.
 */
public record RegisterRequest(

        @NotBlank(message = "Họ không được để trống")
        @Size(max = 100)
        String lastName,

        @NotBlank(message = "Tên không được để trống")
        @Size(max = 100)
        String firstName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Size(max = 20)
        @Pattern (
                regexp = "^0[35789]\\d{8}$",
                message = "Số điện thoại không hợp lệ"
        )
        String phoneNumber,

        @NotBlank(message = "Email không được để trống")
        @Size(max = 255, message = "Email không được vượt quá 255 ký tự")
        @Email(message = "Email không hợp lệ")
        String email,

        @NotBlank(message = "Mật khẩu không được để trống")
        @Size(min = 8, max = 72)
        String password,

        @NotBlank(message = "Vui lòng xác nhận mật khẩu")
        String confirmPassword,

        @AssertTrue(message = "Bạn chưa chấp nhận điều khoản sử dụng")
        boolean acceptedTerms

) {}
