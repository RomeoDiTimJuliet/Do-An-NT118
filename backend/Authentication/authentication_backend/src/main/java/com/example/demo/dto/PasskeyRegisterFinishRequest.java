package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * credential: chuoi JSON registrationResponseJson do Credential Manager tra ve.
 * name: ten goi nho do nguoi dung dat (tuy chon).
 */
public record PasskeyRegisterFinishRequest(

        @NotBlank(message = "Thiếu mã yêu cầu")
        @Size(max = 100, message = "Mã yêu cầu không hợp lệ")
        String requestId,

        @NotBlank(message = "Thiếu dữ liệu mã khóa")
        @Size(max = 20000, message = "Dữ liệu mã khóa quá dài")
        String credential,

        @Size(max = 100, message = "Tên mã khóa tối đa 100 ký tự")
        String name

) {
}
