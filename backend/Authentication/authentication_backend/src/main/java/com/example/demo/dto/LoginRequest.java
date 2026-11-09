package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Yeu cau dang nhap bang so dien thoai HOAC email.
 *
 * <p>Gui mot trong hai truong:
 * <ul>
 *   <li>{@code {"phoneNumber":"0901234567","password":"..."}}</li>
 *   <li>{@code {"email":"an@example.com","password":"..."}}</li>
 * </ul>
 *
 * <p>Neu gui ca hai, {@code email} duoc uu tien. Toi thieu mot truong phai
 * co gia tri; {@code AuthService} tra 400 voi thong bao chung neu thieu ca
 * hai.
 *
 * <p>Dinh dang {@code phoneNumber} duoc kiem tra trong service thay vi bang
 * {@code @Pattern}: client cu gui gia tri nguoi dung nhap vao truong nay,
 * ma gia tri do co the la email.
 */
public record LoginRequest(

        String phoneNumber,

        String email,

        @NotBlank(message = "Mật khẩu không được để trống")
        String password

) {

    /** Dinh danh da chon: email neu co, nguoc lai so dien thoai. */
    public String resolvedIdentifier() {
        if (email != null && !email.isBlank()) {
            return email;
        }
        return phoneNumber;
    }
}
