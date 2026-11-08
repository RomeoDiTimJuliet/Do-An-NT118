package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Dat lai mat khau bang ma TOTP (6 so) hoac ma khoi phuc (XXXXX-XXXXX).
 */
public record ResetPasswordRequest(

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(
                regexp = "^0[35789]\\d{8}$",
                message = "Số điện thoại không hợp lệ"
        )
        String phoneNumber,

        @NotBlank(message = "Mã xác thực không được để trống")
        @Size(
                min = 6,
                max = 15,
                message = "Mã xác thực không hợp lệ"
        )
        String code,

        @NotBlank(message = "Mật khẩu mới không được để trống")
        @Size(
                min = 8,
                max = 72,
                message = "Mật khẩu phải từ 8 đến 72 ký tự"
        )
        String newPassword,

        @NotBlank(message = "Xác nhận mật khẩu không được để trống")
        String confirmPassword

) {
}