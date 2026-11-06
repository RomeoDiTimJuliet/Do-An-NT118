package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.SendOtpRequest;
import com.example.demo.dto.VerifyOtpRequest;
import com.example.demo.service.OtpService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth/otp")
public class OtpController {

    private final OtpService otpService;

    public OtpController(OtpService otpService) {
        this.otpService = otpService;
    }

    @PostMapping("/send")
    public ResponseEntity<ApiResponse<Void>> sendOtp(
            @Valid @RequestBody SendOtpRequest request
    ) {

        otpService.sendRegistrationOtp(request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "OTP đã được tạo thành công",
                        null
                )
        );
    }

    @PostMapping("/verify")
    public ResponseEntity<ApiResponse<Void>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request
    ) {

        var result = otpService.verifyRegistrationOtp(request);

        return switch (result) {

            case VERIFIED -> ResponseEntity.ok(
                    new ApiResponse<>(
                            true,
                            "Xác minh số điện thoại thành công",
                            null
                    )
            );

            case INVALID -> ResponseEntity.badRequest().body(
                    new ApiResponse<>(
                            false,
                            "Mã OTP không hợp lệ",
                            null
                    )
            );

            case EXPIRED -> ResponseEntity.badRequest().body(
                    new ApiResponse<>(
                            false,
                            "Mã OTP đã hết hạn",
                            null
                    )
            );

            case TOO_MANY_ATTEMPTS -> ResponseEntity
                    .status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(
                            new ApiResponse<>(
                                    false,
                                    "Bạn đã nhập sai OTP quá số lần cho phép",
                                    null
                            )
                    );

            case ALREADY_VERIFIED -> ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(
                            new ApiResponse<>(
                                    false,
                                    "Số điện thoại đã được xác minh",
                                    null
                            )
                    );
        };
    }
}
