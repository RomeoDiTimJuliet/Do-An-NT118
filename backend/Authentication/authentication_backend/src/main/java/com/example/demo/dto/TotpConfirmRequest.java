package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TotpConfirmRequest(

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(
                regexp = "^0[35789]\\d{8}$",
                message = "Số điện thoại không hợp lệ"
        )
        String phoneNumber,

        @NotBlank(message = "Mã xác thực không được để trống")
        @Pattern(
                regexp = "\\d{6}",
                message = "Mã xác thực phải gồm đúng 6 chữ số"
        )
        String code

) {
}