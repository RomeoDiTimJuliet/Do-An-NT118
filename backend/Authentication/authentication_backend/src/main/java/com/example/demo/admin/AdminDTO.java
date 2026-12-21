package com.example.demo.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public final class AdminDTO {

    private AdminDTO() {}

    public record AdminLoginRequest(

            @NotBlank(message = "Vui lòng nhập tên đăng nhập")
            @Size(max = 100, message = "Tên đăng nhập quá dài")
            String username,

            @NotBlank(message = "Vui lòng nhập mật khẩu")
            @Size(max = 200, message = "Mật khẩu quá dài")
            String password
    ) {}

    public record AdminLoginResponse(
            String username,
            String accessToken,
            String tokenType,
            long expiresInSeconds
    ) {}

    public record AdminProfileResponse(
            String username,
            String role,
            String tokenType
    ) {}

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

    public record AdminLockRequest(

            @Size(max = 255, message = "Lý do khóa tối đa 255 ký tự")
            String reason
    ) {}

    /**
     * Xoa vinh vien mot tai khoan. Bat buoc nhap lai dung so dien thoai
     * de tranh bam nham.
     */
    public record AdminDeleteUserRequest(

            @NotBlank(message = "Vui lòng nhập số điện thoại để xác nhận")
            String confirmPhoneNumber
    ) {}

    public record AdminActionResult(
            String message,
            Long userId,
            String action
    ) {}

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
}
