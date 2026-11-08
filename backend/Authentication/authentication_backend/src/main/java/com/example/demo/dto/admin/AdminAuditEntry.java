package com.example.demo.dto.admin;

import java.time.OffsetDateTime;

/**
 * Mot dong trong nhat ky thao tac quan tri.
 */
public record AdminAuditEntry(
        Long id,
        String adminUsername,
        String action,
        String actionLabel,
        Long targetUserId,
        String targetPhone,
        String detail,
        OffsetDateTime createdAt
) {}
