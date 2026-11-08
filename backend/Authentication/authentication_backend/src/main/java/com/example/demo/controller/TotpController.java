package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.TotpConfirmRequest;
import com.example.demo.dto.TotpConfirmResponse;
import com.example.demo.dto.TotpSetupRequest;
import com.example.demo.dto.TotpSetupResponse;
import com.example.demo.service.TotpEnrollmentService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Thiet lap va xac nhan TOTP (Google Authenticator).
 *
 * Ca 2 endpoint deu nam trong danh sach permitAll cua SecurityConfig
 * vi nguoi dung chua co access token tai thoi diem nay.
 */
@RestController
@RequestMapping("/api/v1/auth/totp")
public class TotpController {

    private final TotpEnrollmentService enrollmentService;

    public TotpController(TotpEnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/setup")
    public ResponseEntity<ApiResponse<TotpSetupResponse>> setup(
            @Valid @RequestBody TotpSetupRequest request
    ) {

        TotpSetupResponse data = enrollmentService.startSetup(
                request.phoneNumber(),
                request.password()
        );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Quét mã QR bằng Google Authenticator để tiếp tục",
                        data
                )
        );
    }

    @PostMapping("/confirm")
    public ResponseEntity<ApiResponse<TotpConfirmResponse>> confirm(
            @Valid @RequestBody TotpConfirmRequest request
    ) {

        var result = enrollmentService.confirm(
                request.phoneNumber(),
                request.code()
        );

        return switch (result.status()) {

            case CONFIRMED -> ResponseEntity.ok(
                    new ApiResponse<>(
                            true,
                            "Xác minh thành công. Hãy lưu lại mã khôi phục",
                            result.data()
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

            case ALREADY_ENABLED -> error(
                    HttpStatus.CONFLICT,
                    "Tài khoản đã xác minh trước đó"
            );
        };
    }

    private ResponseEntity<ApiResponse<TotpConfirmResponse>> error(
            HttpStatus status,
            String message
    ) {
        return ResponseEntity.status(status).body(
                new ApiResponse<>(false, message, null)
        );
    }
}