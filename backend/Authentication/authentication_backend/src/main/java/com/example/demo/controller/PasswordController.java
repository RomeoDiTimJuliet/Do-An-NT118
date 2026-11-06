package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.ForgotPasswordRequest;
import com.example.demo.dto.ResetPasswordRequest;
import com.example.demo.dto.ChangePasswordRequest;

import com.example.demo.service.PasswordService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/password")
public class PasswordController {

    private final PasswordService passwordService;

    public PasswordController(
            PasswordService passwordService
    ) {
        this.passwordService = passwordService;
    }

    @PostMapping("/forgot")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {

        passwordService.forgotPassword(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Nếu tài khoản hợp lệ, mã xác minh sẽ được gửi",
                        null
                )
        );
    }

    @PostMapping("/reset")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {

        var result = passwordService.resetPassword(request);

        return switch (result) {

            case SUCCESS -> ResponseEntity.ok(
                    new ApiResponse<>(
                            true,
                            "Đặt lại mật khẩu thành công",
                            null
                    )
            );

            case INVALID_OTP -> error(
                    HttpStatus.BAD_REQUEST,
                    "Mã OTP không hợp lệ"
            );

            case EXPIRED_OTP -> error(
                    HttpStatus.BAD_REQUEST,
                    "Mã OTP đã hết hạn"
            );

            case TOO_MANY_ATTEMPTS -> error(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Bạn đã nhập sai OTP quá số lần cho phép"
            );

            case SAME_PASSWORD -> error(
                    HttpStatus.BAD_REQUEST,
                    "Mật khẩu mới không được trùng mật khẩu cũ"
            );
        };
    }

    @PostMapping("/change")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication
    ) {

        // JWT Filter đặt User ID vào principal
        Long userId = Long.parseLong(
                authentication.getName()
        );

        var result = passwordService.changePassword(
                userId,
                request
        );

        return switch (result) {

            case SUCCESS -> ResponseEntity.ok(
                    new ApiResponse<>(
                            true,
                            "Đổi mật khẩu thành công. Vui lòng đăng nhập lại",
                            null
                    )
            );

            case WRONG_CURRENT_PASSWORD -> error(
                    HttpStatus.BAD_REQUEST,
                    "Mật khẩu hiện tại không chính xác"
            );

            case SAME_PASSWORD -> error(
                    HttpStatus.BAD_REQUEST,
                    "Mật khẩu mới không được trùng mật khẩu cũ"
            );
        };
    }

    // Hàm hỗ trợ tạo response lỗi
    private ResponseEntity<ApiResponse<Void>> error(
            HttpStatus status,
            String message
    ) {
        return ResponseEntity.status(status).body(
                new ApiResponse<>(
                        false,
                        message,
                        null
                )
        );
    }
}
