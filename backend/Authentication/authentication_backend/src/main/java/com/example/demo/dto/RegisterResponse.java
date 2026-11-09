package com.example.demo.dto;

/**
 * Phan hoi sau khi dang ky thanh cong.
 *
 * <p>totp chua secret + otpauthUri de app hien QR cho Google Authenticator.
 * Secret chi tra ve mot lan tai buoc nay.
 *
 * <p>email duoc tra ve o dang chu thuong da chuan hoa de app hien thi dung
 * gia tri da luu.
 */
public record RegisterResponse(
        Long userId,
        String phoneNumber,
        String email,
        boolean phoneVerified,
        boolean verificationRequired,
        TotpSetupResponse totp
) {
}
