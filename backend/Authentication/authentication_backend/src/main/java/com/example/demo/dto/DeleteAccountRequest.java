package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

public record DeleteAccountRequest(

        @NotBlank(
                message = "Mật khẩu xác nhận không được để trống"
        )
        String password

) {}
