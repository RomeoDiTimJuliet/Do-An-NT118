package com.example.demo.dto;

/**
 * Ket qua buoc 2 cua dang nhap Google: da gan so dien thoai va da
 * sinh khoa TOTP de nguoi dung quet QR.
 *
 * Tai khoan CHUA duoc kich hoat o buoc nay - phai xac nhan ma TOTP
 * o buoc 3 thi moi co phien dang nhap.
 */
public record GooglePhoneLinkResponse(
        Long userId,
        String phoneNumber,
        TotpSetupResponse totp
) {
}
