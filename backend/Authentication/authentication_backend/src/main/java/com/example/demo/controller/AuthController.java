package com.example.demo.controller;

import com.example.demo.common.ApiResponse;
import com.example.demo.dto.AuthDTO;
import com.example.demo.dto.UserDTO;
import com.example.demo.service.AuthService;
import com.example.demo.service.session.AuthSessionService;
import com.example.demo.service.user.UserService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final AuthSessionService sessionService;

    public AuthController(AuthService authService, UserService userService, AuthSessionService sessionService) {
        this.sessionService = sessionService;
        this.userService = userService;
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthDTO.RegisterResponse>> register(
            @Valid @RequestBody AuthDTO.RegisterRequest request
    ) {
        AuthDTO.RegisterResponse result = authService.register(request);

        ApiResponse<AuthDTO.RegisterResponse> response =
                new ApiResponse<>(
                        true,
                        "Đăng ký thành công. Vui lòng xác minh bằng Google Authenticator.",
                        result
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthDTO.LoginResponse>> login(
            @Valid @RequestBody AuthDTO.LoginRequest request
    ) {

        AuthDTO.LoginResponse result = authService.login(request);

        ApiResponse<AuthDTO.LoginResponse> response =
                new ApiResponse<>(
                        true,
                        "Login successful",
                        result
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthDTO.LoginResponse>> refresh(
            @Valid @RequestBody AuthDTO.RefreshRequest request
    ) {
        AuthDTO.LoginResponse result = sessionService.refresh(request);

        ApiResponse<AuthDTO.LoginResponse> response =
                new ApiResponse<>(
                        true,
                        "Token refreshed successfully",
                        result
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody AuthDTO.RefreshRequest request
    ) {
        sessionService.logout(request);

        ApiResponse<Void> response =
                new ApiResponse<>(
                        true,
                        "Đăng xuất thành công",
                        null
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserDTO.UserProfileResponse>> me(
            Authentication authentication
    ) {

        Long userId = Long.parseLong(authentication.getName());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Xác thực thành công",
                        userService.getProfile(userId)
                )
        );
    }

}
