package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.admin.AdminActionResult;
import com.example.demo.dto.admin.AdminAuditEntry;
import com.example.demo.dto.admin.AdminDeleteUserRequest;
import com.example.demo.dto.admin.AdminLockRequest;
import com.example.demo.dto.admin.AdminLoginRequest;
import com.example.demo.dto.admin.AdminLoginResponse;
import com.example.demo.dto.admin.AdminProfileResponse;
import com.example.demo.dto.admin.AdminStatsResponse;
import com.example.demo.dto.admin.AdminUserDetail;
import com.example.demo.dto.admin.AdminUserSummary;
import com.example.demo.dto.admin.PageResponse;

import com.example.demo.service.AdminAuthService;
import com.example.demo.service.AdminUserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * API cho trang quan tri.
 *
 * Toan bo duoi /api/v1/admin/** (tru /auth/login) deu yeu cau
 * header: Authorization: Bearer &lt;admin token&gt;
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminAuthService adminAuthService;
    private final AdminUserService adminUserService;

    public AdminController(
            AdminAuthService adminAuthService,
            AdminUserService adminUserService
    ) {
        this.adminAuthService = adminAuthService;
        this.adminUserService = adminUserService;
    }

    // ==================================================================
    // Xac thuc
    // ==================================================================

    @PostMapping("/auth/login")
    public ResponseEntity<ApiResponse<AdminLoginResponse>> login(
            @Valid @RequestBody AdminLoginRequest request,
            HttpServletRequest httpRequest
    ) {

        AdminLoginResponse response = adminAuthService.login(
                request,
                clientIp(httpRequest)
        );

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Đăng nhập thành công",
                response
        ));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<AdminProfileResponse>> me(
            Authentication authentication
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Thông tin quản trị viên",
                adminAuthService.profile(authentication.getName())
        ));
    }

    // ==================================================================
    // Tong quan
    // ==================================================================

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<AdminStatsResponse>> stats() {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Số liệu tổng quan",
                adminUserService.stats()
        ));
    }

    // ==================================================================
    // Nguoi dung
    // ==================================================================

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<AdminUserSummary>>> users(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Danh sách người dùng",
                adminUserService.listUsers(q, status, page, size, sort)
        ));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<AdminUserDetail>> user(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Chi tiết người dùng",
                adminUserService.getUser(id)
        ));
    }

    @PostMapping("/users/{id}/lock")
    public ResponseEntity<ApiResponse<AdminActionResult>> lock(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) AdminLockRequest request,
            Authentication authentication
    ) {

        String reason = request == null ? null : request.reason();

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Đã khóa tài khoản",
                adminUserService.lockUser(
                        id,
                        reason,
                        authentication.getName()
                )
        ));
    }

    @PostMapping("/users/{id}/unlock")
    public ResponseEntity<ApiResponse<AdminActionResult>> unlock(
            @PathVariable Long id,
            Authentication authentication
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Đã mở khóa tài khoản",
                adminUserService.unlockUser(
                        id,
                        authentication.getName()
                )
        ));
    }

    @PostMapping("/users/{id}/sessions/revoke")
    public ResponseEntity<ApiResponse<AdminActionResult>> revokeSessions(
            @PathVariable Long id,
            Authentication authentication
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Đã thu hồi phiên đăng nhập",
                adminUserService.revokeSessions(
                        id,
                        authentication.getName()
                )
        ));
    }

    @PostMapping("/users/{id}/totp/reset")
    public ResponseEntity<ApiResponse<AdminActionResult>> resetTotp(
            @PathVariable Long id,
            Authentication authentication
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Đã đặt lại TOTP",
                adminUserService.resetTotp(
                        id,
                        authentication.getName()
                )
        ));
    }

    @PostMapping("/users/{id}/delete")
    public ResponseEntity<ApiResponse<AdminActionResult>> deleteUser(
            @PathVariable Long id,
            @Valid @RequestBody AdminDeleteUserRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Đã xóa tài khoản",
                adminUserService.deleteUser(
                        id,
                        request,
                        authentication.getName()
                )
        ));
    }

    // ==================================================================
    // Nhat ky thao tac
    // ==================================================================

    @GetMapping("/audit")
    public ResponseEntity<ApiResponse<PageResponse<AdminAuditEntry>>> audit(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {

        return ResponseEntity.ok(new ApiResponse<>(
                true,
                "Nhật ký thao tác quản trị",
                adminUserService.listAuditLog(page, size)
        ));
    }

    // ==================================================================

    /**
     * Lay IP that cua client. Khi chay sau Cloudflare Tunnel, IP goc
     * nam trong header CF-Connecting-IP / X-Forwarded-For.
     */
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
