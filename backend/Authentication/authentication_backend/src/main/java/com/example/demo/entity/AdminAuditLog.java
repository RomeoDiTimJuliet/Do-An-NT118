package com.example.demo.entity;

import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Nhat ky thao tac quan tri (audit log).
 *
 * Moi thao tac thay doi trang thai nguoi dung deu duoc ghi lai de
 * biet ai da lam gi, vao luc nao. Chi ghi them, khong sua/xoa.
 */
@Entity
@Table(name = "admin_audit_log")
public class AdminAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admin_username", nullable = false, length = 100)
    private String adminUsername;

    /** Ma thao tac: USER_LOCKED, USER_UNLOCKED, SESSIONS_REVOKED, ... */
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    @Column(name = "target_user_id")
    private Long targetUserId;

    @Column(name = "target_phone", length = 255)
    private String targetPhone;

    @Column(name = "detail", length = 500)
    private String detail;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public AdminAuditLog() {
    }

    public AdminAuditLog(
            String adminUsername,
            String action,
            Long targetUserId,
            String targetPhone,
            String detail
    ) {
        this.adminUsername = adminUsername;
        this.action = action;
        this.targetUserId = targetUserId;
        this.targetPhone = targetPhone;
        this.detail = detail;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }

    public Long getId() {
        return id;
    }

    public String getAdminUsername() {
        return adminUsername;
    }

    public String getAction() {
        return action;
    }

    public Long getTargetUserId() {
        return targetUserId;
    }

    public String getTargetPhone() {
        return targetPhone;
    }

    public String getDetail() {
        return detail;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
