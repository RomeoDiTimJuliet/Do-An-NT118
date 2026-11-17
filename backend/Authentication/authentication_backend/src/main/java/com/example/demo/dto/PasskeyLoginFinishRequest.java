package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * credential: chuoi JSON authenticationResponseJson do Credential Manager
 * tra ve.
 */
public record PasskeyLoginFinishRequest(

        @NotBlank(message = "Thiếu mã yêu cầu")
        @Size(max = 100, message = "Mã yêu cầu không hợp lệ")
        String requestId,

        @NotBlank(message = "Thiếu dữ liệu mã khóa")
        @Size(max = 20000, message = "Dữ liệu mã khóa quá dài")
        String credential

) {
}
