package com.example.demo.dto;

import jakarta.validation.constraints.Size;

/**
 * Yeu cau xac nhan xoa tai khoan.
 *
 * password duoc de trong CHI khi tai khoan chua co mat khau (tao bang
 * Google). UserService tu choi mat khau rong neu tai khoan da co mat
 * khau, nen khong lam giam bao mat.
 */
public record DeleteAccountRequest(

        @Size(max = 72, message = "Mật khẩu không được vượt quá 72 ký tự")
        String password

) {}
