package com.example.demo.dto.admin;

import jakarta.validation.constraints.NotBlank;

/**
 * Xoa vinh vien mot tai khoan. Bat buoc nhap lai dung so dien thoai
 * de tranh bam nham.
 */
public record AdminDeleteUserRequest(

        @NotBlank(message = "Vui lòng nhập số điện thoại để xác nhận")
        String confirmPhoneNumber
) {}
