package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Yeu cau lay lai ma QR TOTP khi nguoi dung dang nhap Google da lien ket
 * so dien thoai nhung thoat giua buoc quet ma.
 *
 * Chi can linkToken: tai khoan da duoc Google xac minh danh tinh, va
 * token nay chi song 15 phut.
 */
public record GoogleTotpResumeRequest(

        @NotBlank(message = "Thiếu phiên liên kết")
        String linkToken

) {
}
