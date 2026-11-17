package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.LoginResponse;
import com.example.demo.dto.PasskeyInfo;
import com.example.demo.dto.PasskeyLoginFinishRequest;
import com.example.demo.dto.PasskeyOptionsResponse;
import com.example.demo.dto.PasskeyRegisterFinishRequest;
import com.example.demo.security.PasskeyRateLimiter;
import com.example.demo.service.PasskeyService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Ma khoa (passkey / WebAuthn).
 *
 * <ul>
 *   <li>{@code login/options} va {@code login/finish}: cong khai (nam trong
 *       permitAll), vi nguoi dung chua co token. Bao ve nam o chu ky cua
 *       ma khoa + challenge dung mot lan + gioi han theo IP.</li>
 *   <li>Cac endpoint con lai can access token; user id luon lay tu JWT.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/auth/passkeys")
public class PasskeyController {

    private final PasskeyService passkeyService;
    private final PasskeyRateLimiter rateLimiter;

    public PasskeyController(
            PasskeyService passkeyService,
            PasskeyRateLimiter rateLimiter
    ) {
        this.passkeyService = passkeyService;
        this.rateLimiter = rateLimiter;
    }

    // ---------------- Dang nhap (cong khai) ----------------

    @PostMapping("/login/options")
    public ResponseEntity<ApiResponse<PasskeyOptionsResponse>> loginOptions(
            HttpServletRequest httpRequest
    ) {

        rateLimiter.checkLogin(clientIp(httpRequest));

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Sẵn sàng đăng nhập bằng mã khóa",
                        passkeyService.startLogin()
                )
        );
    }

    @PostMapping("/login/finish")
    public ResponseEntity<ApiResponse<LoginResponse>> loginFinish(
            @Valid @RequestBody PasskeyLoginFinishRequest request,
            HttpServletRequest httpRequest
    ) {

        rateLimiter.checkLogin(clientIp(httpRequest));

        LoginResponse data = passkeyService.finishLogin(
                request.requestId(),
                request.credential()
        );

        return ResponseEntity.ok(
                new ApiResponse<>(true, "Đăng nhập thành công", data)
        );
    }

    // ---------------- Quan ly ma khoa (can dang nhap) ----------------

    @PostMapping("/register/options")
    public ResponseEntity<ApiResponse<PasskeyOptionsResponse>> registerOptions(
            Authentication authentication
    ) {

        Long userId = Long.parseLong(authentication.getName());

        rateLimiter.checkRegister(userId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Sẵn sàng tạo mã khóa",
                        passkeyService.startRegistration(userId)
                )
        );
    }

    @PostMapping("/register/finish")
    public ResponseEntity<ApiResponse<PasskeyInfo>> registerFinish(
            @Valid @RequestBody PasskeyRegisterFinishRequest request,
            Authentication authentication
    ) {

        Long userId = Long.parseLong(authentication.getName());

        rateLimiter.checkRegister(userId);

        PasskeyInfo data = passkeyService.finishRegistration(
                userId,
                request.requestId(),
                request.credential(),
                request.name()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Đã tạo mã khóa", data));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PasskeyInfo>>> list(
            Authentication authentication
    ) {

        Long userId = Long.parseLong(authentication.getName());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Danh sách mã khóa",
                        passkeyService.list(userId)
                )
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            Authentication authentication
    ) {

        Long userId = Long.parseLong(authentication.getName());

        passkeyService.delete(userId, id);

        return ResponseEntity.ok(
                new ApiResponse<>(true, "Đã xóa mã khóa", null)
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
