package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

/** {@code PUT /api/v1/users/me/phone}: doi so dien thoai, can ma TOTP. */
public record ChangePhoneRequest(

        @NotBlank(message = "Vui lòng nhập số điện thoại mới")
        String newPhone,

        @NotBlank(message = "Vui lòng nhập mã xác thực")
        String code

) {
}
