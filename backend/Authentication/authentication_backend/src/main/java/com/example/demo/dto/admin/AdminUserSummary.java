package com.example.demo.dto.admin;

import java.time.OffsetDateTime;

/**
 * Mot dong trong bang danh sach nguoi dung cua trang quan tri.
 *
 * phoneNumber co the NULL: tai khoan tao bang Google chua lien ket
 * so dien thoai. Khi do email la dinh danh duy nhat de nhan biet.
 */
public record AdminUserSummary(
        Long id,
        String phoneNumber,
        String email,
        String firstName,
        String lastName,
        String fullName,
        boolean phoneVerified,
        boolean totpEnabled,
        boolean googleLinked,
        boolean locked,
        OffsetDateTime createdAt,
        OffsetDateTime lastLoginAt,
        long activeSessions
) {}
