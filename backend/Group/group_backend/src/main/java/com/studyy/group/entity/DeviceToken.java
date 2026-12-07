package com.studyy.group.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Token FCM của một thiết bị. Một token chỉ thuộc một người dùng (đăng nhập tài khoản khác thì chuyển chủ). */
@Entity
@Table(name = "device_tokens")
public class DeviceToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 512, unique = true)
    private String token;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected DeviceToken() {
    }

    public DeviceToken(Long userId, String token) {
        this.userId = userId;
        this.token = token;
    }

    public Long getUserId() { return userId; }
    public String getToken() { return token; }

    public void assignTo(Long userId) {
        this.userId = userId;
        this.updatedAt = Instant.now();
    }
}
