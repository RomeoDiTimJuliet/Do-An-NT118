package com.example.demo.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminLoginRequest(

        @NotBlank(message = "Vui lòng nhập tên đăng nhập")
        @Size(max = 100, message = "Tên đăng nhập quá dài")
        String username,

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        @Size(max = 200, message = "Mật khẩu quá dài")
        String password
) {}
