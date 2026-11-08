package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Yeu cau dang nhap bang Google (luong Credential Manager - Flow A).
 *
 * idToken la chuoi JWT do Google phat hanh cho app Android. Server
 * xac minh chu ky + audience truoc khi tin bat ky truong nao ben trong.
 */
public record GoogleLoginRequest(

        @NotBlank(message = "Thiếu mã đăng nhập Google")
        String idToken

) {
}
