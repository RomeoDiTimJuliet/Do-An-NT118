package com.example.demo.dto.admin;

import java.time.OffsetDateTime;

/**
 * Chi tiet mot nguoi dung, dung cho panel ben phai cua trang quan tri.
 *
 * phoneNumber co the NULL voi tai khoan Google chua lien ket so dien thoai.
 */
public record AdminUserDetail(
        Long id,
        String phoneNumber,
        String email,
        String firstName,
        String lastName,
        String fullName,
        boolean phoneVerified,
        boolean totpEnabled,
        boolean googleLinked,
        OffsetDateTime totpConfirmedAt,
        boolean locked,
        OffsetDateTime lockedAt,
        String lockedReason,
        OffsetDateTime createdAt,
        OffsetDateTime lastLoginAt,
        long activeSessions,
        long recoveryCodesLeft,
        long auditEntries
) {}
