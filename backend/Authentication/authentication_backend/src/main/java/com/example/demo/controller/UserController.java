package com.example.demo.controller;

import com.example.demo.common.ApiResponse;
import com.example.demo.dto.UserDTO;
import com.example.demo.service.user.AvatarService;
import com.example.demo.service.user.LinkedAccountService;
import com.example.demo.service.user.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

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
    private final LinkedAccountService linkedAccountService;
    private final AvatarService avatarService;

    public UserController(
            UserService userService,
            LinkedAccountService linkedAccountService,
            AvatarService avatarService
    ) {
        this.avatarService = avatarService;
        this.userService = userService;
        this.linkedAccountService = linkedAccountService;
    }

    /** Doi so dien thoai, can ma TOTP. */
    @PutMapping("/me/phone")
    public ResponseEntity<ApiResponse<UserDTO.UserProfileResponse>> changePhone(
            @Valid @RequestBody UserDTO.ChangePhoneRequest request,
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
    public ResponseEntity<ApiResponse<UserDTO.UserProfileResponse>> linkGoogle(
            @Valid @RequestBody UserDTO.LinkGoogleRequest request,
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
    public ResponseEntity<ApiResponse<UserDTO.UserProfileResponse>> updateProfile(
            @Valid @RequestBody UserDTO.UpdateProfileRequest request,
            Authentication authentication
    ) {

        Long userId = Long.parseLong(authentication.getName());

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Cập nhật hồ sơ thành công",
                        userService.updateProfile(userId, request)
                )
        );
    }

    /**
     * Dat anh dai dien: body la byte anh (JPEG/PNG/WebP, toi da 2 MB), khong dung multipart.
     * Tra ve ho so moi (co avatarVersion) de app cap nhat ngay.
     */
    @PutMapping("/me/avatar")
    public ResponseEntity<ApiResponse<UserDTO.UserProfileResponse>> setAvatar(
            HttpServletRequest request,
            Authentication authentication
    ) throws IOException {
        Long userId = Long.parseLong(authentication.getName());
        if (request.getContentLengthLong() > AvatarService.MAX_BYTES) {
            throw new IllegalArgumentException("Ảnh tối đa 2 MB");
        }
        // Doc toi da MAX+1 byte: du de phat hien anh qua lon ma khong nap het body vao RAM.
        byte[] body = request.getInputStream().readNBytes(AvatarService.MAX_BYTES + 1);
        avatarService.save(userId, body);
        return ResponseEntity.ok(new ApiResponse<>(
                true, "Đã cập nhật ảnh đại diện", userService.getProfile(userId)));
    }

    /** Xoa anh tu tai len (quay ve anh Google hoac chu cai dau). */
    @DeleteMapping("/me/avatar")
    public ResponseEntity<ApiResponse<UserDTO.UserProfileResponse>> clearAvatar(
            Authentication authentication
    ) {
        Long userId = Long.parseLong(authentication.getName());
        avatarService.delete(userId);
        return ResponseEntity.ok(new ApiResponse<>(
                true, "Đã xóa ảnh đại diện", userService.getProfile(userId)));
    }

    /** Anh dai dien cua mot nguoi (nguoi dang nhap nao cung xem duoc, vd. thanh vien nhom). */
    @GetMapping("/{id}/avatar")
    public ResponseEntity<byte[]> avatar(
            @PathVariable Long id,
            @RequestHeader(value = "If-None-Match", required = false) String ifNoneMatch
    ) {
        UserDTO.AvatarData avatar = avatarService.get(id);
        // Anh doi thi ETag doi; client luon hoi lai, gap ETag cu thi nhan 304 (khong cache cu 24 gio).
        String etag = "\"" + avatar.version() + "\"";
        if (etag.equals(ifNoneMatch)) {
            return ResponseEntity.status(304)
                    .eTag(etag)
                    .header("Cache-Control", "private, no-cache")
                    .build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(avatar.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "private, no-cache")
                .eTag(etag)
                .body(avatar.data());
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
            @Valid @RequestBody UserDTO.DeleteAccountRequest request,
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