package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.ChangePhoneRequest;
import com.example.demo.dto.DeleteAccountRequest;
import com.example.demo.dto.LinkGoogleRequest;
import com.example.demo.dto.UpdateProfileRequest;
import com.example.demo.dto.UserProfileResponse;
import com.example.demo.service.AuthService;
import com.example.demo.service.LinkedAccountService;
import com.example.demo.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Thao tac tren tai khoan dang dang nhap ({@code /api/v1/users}).
 *
 * <p>User ID luon lay tu JWT ({@code authentication.getName()}), khong bao gio
 * tu request body — neu khong nguoi dung co the sua/xoa tai khoan cua nguoi
 * khac bang cach doi id trong payload.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    private final LinkedAccountService linkedAccountService;

    public UserController(
            UserService userService,
            AuthService authService,
            LinkedAccountService linkedAccountService
    ) {
        this.userService = userService;
        this.authService = authService;
        this.linkedAccountService = linkedAccountService;
    }

    /** Doi so dien thoai, can ma TOTP. */
    @PutMapping("/me/phone")
    public ResponseEntity<ApiResponse<UserProfileResponse>> changePhone(
            @Valid @RequestBody ChangePhoneRequest request,
            Authentication authentication
    ) {
        Long userId = Long.parseLong(authentication.getName());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Đổi số điện thoại thành công",
                        linkedAccountService.changePhone(
                                userId, request.newPhone(), request.code())
                )
        );
    }

    /** Lien ket Google, chi lam duoc mot lan. */
    @PostMapping("/me/google")
    public ResponseEntity<ApiResponse<UserProfileResponse>> linkGoogle(
            @Valid @RequestBody LinkGoogleRequest request,
            Authentication authentication
    ) {
        Long userId = Long.parseLong(authentication.getName());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Liên kết Google thành công",
                        linkedAccountService.linkGoogle(
                                userId, request.idToken())
                )
        );
    }

    /**
     * Sua ho va ten cua chinh minh.
     *
     * <p>Tra ve cung hinh dang voi {@code GET /auth/me} de app cap nhat man
     * hinh Profile ma khong phai goi them mot request.
     */
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication
    ) {

        Long userId = Long.parseLong(authentication.getName());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Cập nhật hồ sơ thành công",
                        authService.updateProfile(userId, request)
                )
        );
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
            @Valid @RequestBody DeleteAccountRequest request,
            Authentication authentication
    ) {

        // Lấy User ID từ JWT đã xác thực
        Long userId = Long.parseLong(
                authentication.getName()
        );

        userService.deleteAccount(userId, request);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Xóa tài khoản thành công",
                        null
                )
        );
    }
}