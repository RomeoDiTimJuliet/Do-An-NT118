package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.dto.RegisterResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.LoginResponse;
import com.example.demo.dto.RefreshRequest;

import com.example.demo.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        RegisterResponse result = authService.register(request);

        ApiResponse<RegisterResponse> response =
                new ApiResponse<>(
                        true,
                        "Registration successful. Verification is required.",
                        result
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {

        LoginResponse result = authService.login(request);

        ApiResponse<LoginResponse> response =
                new ApiResponse<>(
                        true,
                        "Login successful",
                        result
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @Valid @RequestBody RefreshRequest request
    ) {
        LoginResponse result = authService.refresh(request);

        ApiResponse<LoginResponse> response =
                new ApiResponse<>(
                        true,
                        "Token refreshed successfully",
                        result
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @Valid @RequestBody RefreshRequest request
    ) {
        authService.logout(request);

        ApiResponse<Void> response =
                new ApiResponse<>(
                        true,
                        "Đăng xuất thành công",
                        null
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<Map<String, String>>> me(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Xác thực thành công",
                        Map.of("userId", authentication.getName())
                )
        );
    }

}
