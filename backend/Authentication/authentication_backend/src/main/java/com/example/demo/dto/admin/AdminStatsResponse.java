package com.example.demo.dto.admin;

/**
 * So lieu tong quan hien thi tren dashboard cua trang quan tri.
 */
public record AdminStatsResponse(
        long totalUsers,
        long verifiedUsers,
        long unverifiedUsers,
        long lockedUsers,
        long totpEnabledUsers,
        long activeSessions,
        long newUsersLast7Days,
        long newUsersLast30Days
) {}
