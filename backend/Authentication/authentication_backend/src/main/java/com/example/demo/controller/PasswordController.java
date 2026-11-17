package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.ForgotPasswordRequest;
import com.example.demo.dto.ResetPasswordRequest;
import com.example.demo.dto.ChangePasswordRequest;

import com.example.demo.service.PasswordService;
import com.example.demo.security.RecoveryRateLimiter;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/auth/password")
public class PasswordController {

    private final PasswordService passwordService;
    private final RecoveryRateLimiter recoveryRateLimiter;

    public PasswordController(
            PasswordService passwordService,
            RecoveryRateLimiter recoveryRateLimiter
    ) {
        this.passwordService = passwordService;
        this.recoveryRateLimiter = recoveryRateLimiter;
    }

    @PostMapping("/forgot")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
            , HttpServletRequest httpRequest
    ) {

        recoveryRateLimiter.checkForgot(clientIp(httpRequest), request.phoneNumber());

        passwordService.forgotPassword(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Nếu tài khoản hợp lệ, hãy nhập mã từ Google Authenticator",
                        null
                )
        );
    }

    @PostMapping("/reset")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
            , HttpServletRequest httpRequest
    ) {

        recoveryRateLimiter.checkReset(clientIp(httpRequest), request.phoneNumber());

        var result = passwordService.resetPassword(request);

        return switch (result) {

            case SUCCESS -> ResponseEntity.ok(
                    new ApiResponse<>(
                            true,
                            "Đặt lại mật khẩu thành công",
                            null
                    )
            );

            case INVALID_CODE -> error(
                    HttpStatus.BAD_REQUEST,
                    "Mã xác thực không đúng hoặc đã hết hiệu lực"
            );

            case TOO_MANY_ATTEMPTS -> error(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Bạn đã nhập sai quá số lần cho phép. "
                            + "Vui lòng thử lại sau 15 phút"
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

            case INVALID_CODE -> error(
                    HttpStatus.BAD_REQUEST,
                    "Mã xác thực không đúng hoặc đã hết hiệu lực"
            );

            case TOO_MANY_ATTEMPTS -> error(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Bạn đã nhập sai quá số lần cho phép. "
                            + "Vui lòng thử lại sau 15 phút"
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

    private String clientIp(HttpServletRequest request) {
        String cloudflareIp = request.getHeader("CF-Connecting-IP");
        if (cloudflareIp != null && !cloudflareIp.isBlank()) {
            return cloudflareIp.trim();
        }

        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }
}
