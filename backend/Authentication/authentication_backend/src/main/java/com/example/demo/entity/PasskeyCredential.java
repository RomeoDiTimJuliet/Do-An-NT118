package com.example.demo.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Mot ma khoa (passkey / WebAuthn credential) cua nguoi dung.
 *
 * Khoa rieng nam tren thiet bi cua nguoi dung; server chi giu khoa cong khai
 * (dang COSE) de kiem tra chu ky. Moi nguoi dung co the co nhieu ma khoa.
 */
@Entity
@Table(name = "passkey_credentials")
public class PasskeyCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Credential ID dang base64url, duy nhat tren toan he thong. */
    @Column(name = "credential_id", nullable = false, unique = true, length = 1400)
    private String credentialId;

    /**
     * User handle (base64url) gui cho authenticator luc dang ky. La so ngau
     * nhien, khong chua thong tin ca nhan. Moi nguoi dung dung chung mot gia
     * tri cho tat ca ma khoa cua minh.
     */
    @Column(name = "user_handle", nullable = false, length = 128)
    private String userHandle;

    /** Khoa cong khai dang COSE_Key (CBOR). */
    @Column(name = "public_key_cose", nullable = false, length = 1024)
    private byte[] publicKeyCose;

    /** Bo dem chu ky; dong bo qua Google Password Manager thuong luon la 0. */
    @Column(name = "sign_count", nullable = false)
    private long signCount;

    /** Danh sach transport, cach nhau bang dau phay (internal,hybrid,...). */
    @Column(name = "transports", length = 100)
    private String transports;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "last_used_at")
    private OffsetDateTime lastUsedAt;

    public PasskeyCredential() {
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

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getCredentialId() {
        return credentialId;
    }

    public void setCredentialId(String credentialId) {
        this.credentialId = credentialId;
    }

    public String getUserHandle() {
        return userHandle;
    }

    public void setUserHandle(String userHandle) {
        this.userHandle = userHandle;
    }

    public byte[] getPublicKeyCose() {
        return publicKeyCose;
    }

    public void setPublicKeyCose(byte[] publicKeyCose) {
        this.publicKeyCose = publicKeyCose;
    }

    public long getSignCount() {
        return signCount;
    }

    public void setSignCount(long signCount) {
        this.signCount = signCount;
    }

    public String getTransports() {
        return transports;
    }

    public void setTransports(String transports) {
        this.transports = transports;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getLastUsedAt() {
        return lastUsedAt;
    }

    public void setLastUsedAt(OffsetDateTime lastUsedAt) {
        this.lastUsedAt = lastUsedAt;
    }
}
