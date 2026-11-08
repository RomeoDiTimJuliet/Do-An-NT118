package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.GoogleLoginRequest;
import com.example.demo.dto.GoogleLoginResponse;
import com.example.demo.dto.GooglePhoneConfirmRequest;
import com.example.demo.dto.GooglePhoneLinkRequest;
import com.example.demo.dto.GooglePhoneLinkResponse;
import com.example.demo.dto.GoogleRegisterResponse;
import com.example.demo.dto.GoogleTotpResumeRequest;
import com.example.demo.service.GoogleAuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Dang nhap bang Google (Credential Manager - Flow A).
 *
 * Cac endpoint deu nam trong danh sach permitAll vi nguoi dung chua
 * co access token. Bao ve nam o viec xac minh ID token cua Google va
 * token lien ket ngan han.
 */
@RestController
@RequestMapping("/api/v1/auth/oauth/google")
public class GoogleAuthController {

    private final GoogleAuthService googleAuthService;

    public GoogleAuthController(GoogleAuthService googleAuthService) {
        this.googleAuthService = googleAuthService;
    }

    /** Buoc 1: doi ID token cua Google lay phien StudyY (hoac linkToken). */
    @PostMapping
    public ResponseEntity<ApiResponse<GoogleLoginResponse>> login(
            @Valid @RequestBody GoogleLoginRequest request
    ) {

        GoogleLoginResponse data =
                googleAuthService.login(request.idToken());

        String message = data.onboardingRequired()
                ? ("PHONE".equals(data.nextStep())
                        ? "Vui lòng liên kết số điện thoại để hoàn tất đăng ký"
                        : "Vui lòng xác nhận mã xác thực hai lớp")
                : "Đăng nhập Google thành công";

        return ResponseEntity.ok(
                new ApiResponse<>(true, message, data)
        );
    }

    /** Buoc 2: gan so dien thoai va lay QR TOTP. */
    @PostMapping("/phone")
    public ResponseEntity<ApiResponse<GooglePhoneLinkResponse>> linkPhone(
            @Valid @RequestBody GooglePhoneLinkRequest request
    ) {

        GooglePhoneLinkResponse data = googleAuthService.linkPhone(
                request.linkToken(),
                request.phoneNumber(),
                request.lastName(),
                request.firstName()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        "Đã liên kết số điện thoại. Vui lòng quét mã QR.",
                        data
                ));
    }

    /** Buoc 2b: lay lai ma QR khi nguoi dung thoat giua luc quet. */
    @PostMapping("/phone/resume")
    public ResponseEntity<ApiResponse<GooglePhoneLinkResponse>> resumeTotp(
            @Valid @RequestBody GoogleTotpResumeRequest request
    ) {

        GooglePhoneLinkResponse data =
                googleAuthService.resumeTotp(request.linkToken());

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Lấy lại mã QR thiết lập xác thực hai lớp",
                data
        ));
    }

    /** Buoc 3: xac nhan ma TOTP, kich hoat tai khoan va cap phien. */
    @PostMapping("/phone/confirm")
    public ResponseEntity<ApiResponse<GoogleRegisterResponse>> confirmPhone(
            @Valid @RequestBody GooglePhoneConfirmRequest request
    ) {

        GoogleRegisterResponse data = googleAuthService.confirmPhone(
                request.linkToken(),
                request.code()
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Kích hoạt tài khoản thành công",
                data
        ));
    }
}
