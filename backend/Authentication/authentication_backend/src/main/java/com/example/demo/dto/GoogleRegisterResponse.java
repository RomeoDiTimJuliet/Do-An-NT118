package com.example.demo.dto;

/**
 * Ket qua buoc 3: tai khoan da kich hoat va co phien dang nhap,
 * kem danh sach ma khoi phuc (chi hien thi mot lan).
 */
public record GoogleRegisterResponse(
        LoginResponse session,
        boolean totpEnabled,
        boolean phoneVerified,
        java.util.List<String> recoveryCodes
) {
}
