package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyOtpRequest(

        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(
                regexp = "^0[35789]\\d{8}$",
                message = "Số điện thoại không hợp lệ"
        )
        String phoneNumber,

        @NotBlank(message = "Mã OTP không được để trống")
        @Pattern(
                regexp = "\\d{6}",
                message = "Mã OTP phải gồm đúng 6 chữ số"
        )
        String otp

) {}
