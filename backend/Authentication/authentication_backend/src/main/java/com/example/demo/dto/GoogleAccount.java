package com.example.demo.dto;

/**
 * Thong tin tai khoan Google da xac minh, tra ve cho app de hien thi
 * o man hinh lien ket so dien thoai.
 */
public record GoogleAccount(
        Long userId,
        String fullName,
        String email,
        String phoneNumber,
        String avatarUrl
) {
}
