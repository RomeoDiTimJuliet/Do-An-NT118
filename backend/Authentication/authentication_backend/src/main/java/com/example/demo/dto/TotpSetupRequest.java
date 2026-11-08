package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Yeu cau cap lai secret TOTP (dung khi nguoi dung da dang ky nhung
 * chua kip quet QR, hoac muon thiet lap lai truoc khi xac nhan).
 */
public record TotpSetupRequest(

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(
                regexp = "^0[35789]\\d{8}$",
                message = "Số điện thoại không hợp lệ"
        )
        String phoneNumber,

        @NotBlank(message = "Mật khẩu không được để trống")
        String password

) {
}