package com.example.demo.dto;

/**
 * Thong tin de app hien QR code cho Google Authenticator.
 *
 * otpauthUri da chua secret, app chi can render QR tu URI nay.
 * secret tra ve rieng de nguoi dung co the nhap tay neu camera loi.
 */
public record TotpSetupResponse(
        Long userId,
        String phoneNumber,
        String secret,
        String otpauthUri,
        String issuer,
        String algorithm,
        int digits,
        int periodSeconds
) {
}