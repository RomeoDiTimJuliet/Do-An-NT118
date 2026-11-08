package com.example.demo.dto.admin;

import jakarta.validation.constraints.Size;

public record AdminLockRequest(

        @Size(max = 255, message = "Lý do khóa tối đa 255 ký tự")
        String reason
) {}
