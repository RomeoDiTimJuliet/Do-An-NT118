package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Buoc 3 cua dang nhap Google: xac nhan ma TOTP dau tien.
 *
 * Chi khi ma dung thi tai khoan moi duoc kich hoat va cap phien
 * dang nhap, dung nhu luong dang ky bang so dien thoai.
 */
public record GooglePhoneConfirmRequest(

        @NotBlank(message = "Thiếu phiên liên kết")
        String linkToken,

        @NotBlank(message = "Vui lòng nhập mã xác thực")
        String code

) {
}
