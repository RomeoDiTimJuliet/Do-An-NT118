package com.example.demo.dto;

/**
 * Phan hoi sau khi dang ky thanh cong.
 *
 * totp chua secret + otpauthUri de app hien QR cho Google Authenticator.
 * Secret chi tra ve mot lan tai buoc nay.
 */
public record RegisterResponse(
        Long userId,
        String phoneNumber,
        boolean phoneVerified,
        boolean verificationRequired,
        TotpSetupResponse totp
) {
}