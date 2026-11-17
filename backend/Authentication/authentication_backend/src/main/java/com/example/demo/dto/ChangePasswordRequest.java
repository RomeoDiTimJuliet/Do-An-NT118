package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Doi mat khau (hoac dat mat khau lan dau voi tai khoan Google).
 *
 * currentPassword duoc de trong CHI khi tai khoan chua co mat khau
 * (tao bang Google). PasswordService kiem tra dieu nay: tai khoan da
 * co mat khau thi bo trong se bi tu choi nhu sai mat khau hien tai.
 */
public record ChangePasswordRequest(

        @Size(max = 72, message = "Mật khẩu không được vượt quá 72 ký tự")
        String currentPassword,

        @NotBlank(message = "Mật khẩu mới không được để trống")
        @Size(
                min = 8,
                max = 72,
                message = "Mật khẩu phải từ 8 đến 72 ký tự"
        )
        String newPassword,

        @NotBlank(message = "Xác nhận mật khẩu không được để trống")
        String confirmPassword,

        @Size(max = 10, message = "Mã xác thực không hợp lệ")
        String totpCode

) {}
