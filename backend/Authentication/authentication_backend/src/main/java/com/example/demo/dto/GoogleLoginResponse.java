package com.example.demo.dto;

/**
 * Ket qua buoc 1 cua dang nhap Google.
 *
 * Co dung hai kha nang:
 *
 *  A. Tai khoan da co so dien thoai va da xac minh TOTP
 *     -> onboardingRequired = false, session != null
 *
 *  B. Tai khoan Google chua hoan tat dang ky
 *     -> onboardingRequired = true, linkToken != null, session = null
 *        nextStep = "PHONE" (chua co so dien thoai)
 *                 | "TOTP"  (da co so dien thoai, chua quet QR)
 *
 * Khong bao gio tra ve ca hai cung luc.
 */
public record GoogleLoginResponse(
        boolean onboardingRequired,
        String nextStep,
        String linkToken,
        long linkTokenExpiresInSeconds,
        GoogleAccount account,
        LoginResponse session
) {
}
