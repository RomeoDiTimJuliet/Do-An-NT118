package com.example.demo.dto;

import com.example.demo.dto.TotpDTO.TotpSetupResponse;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDTO {

    private AuthDTO() {}

    /**
     * Yeu cau dang ky tai khoan.
     *
     * <p>Email la BAT BUOC va la mot dinh danh dang nhap: nguoi dung co the
     * dang nhap bang so dien thoai hoac bang email. Email duoc luu o dang
     * chu thuong de so sanh khong phan biet hoa/thuong.
     *
     * <p>Email KHONG duoc xac minh bang OTP (he thong khong cau hinh SMTP).
     * Vi vay email chi dung de dang nhap va hien thi; viec dat lai mat khau
     * van phai qua ma TOTP / ma khoi phuc.
     */
    public record RegisterRequest(

            @NotBlank(message = "Họ không được để trống")
            @Size(max = 100)
            String lastName,

            @NotBlank(message = "Tên không được để trống")
            @Size(max = 100)
            String firstName,

            @NotBlank(message = "Số điện thoại không được để trống")
            @Size(max = 20)
            @Pattern (
                    regexp = "^0[35789]\\d{8}$",
                    message = "Số điện thoại không hợp lệ"
            )
            String phoneNumber,

            @NotBlank(message = "Email không được để trống")
            @Size(max = 255, message = "Email không được vượt quá 255 ký tự")
            @Email(message = "Email không hợp lệ")
            String email,

            @NotBlank(message = "Mật khẩu không được để trống")
            @Size(min = 8, max = 72)
            String password,

            @NotBlank(message = "Vui lòng xác nhận mật khẩu")
            String confirmPassword,

            @AssertTrue(message = "Bạn chưa chấp nhận điều khoản sử dụng")
            boolean acceptedTerms

    ) {}

    /**
     * Phan hoi sau khi dang ky thanh cong.
     *
     * <p>totp chua secret + otpauthUri de app hien QR cho Google Authenticator.
     * Secret chi tra ve mot lan tai buoc nay.
     *
     * <p>email duoc tra ve o dang chu thuong da chuan hoa de app hien thi dung
     * gia tri da luu.
     */
    public record RegisterResponse(
            Long userId,
            String phoneNumber,
            String email,
            boolean phoneVerified,
            boolean verificationRequired,
            TotpSetupResponse totp
    ) {
    }

    /**
     * Yeu cau dang nhap bang so dien thoai HOAC email.
     *
     * <p>Gui mot trong hai truong:
     * <ul>
     *   <li>{@code {"phoneNumber":"0901234567","password":"..."}}</li>
     *   <li>{@code {"email":"an@example.com","password":"..."}}</li>
     * </ul>
     *
     * <p>Neu gui ca hai, {@code email} duoc uu tien. Toi thieu mot truong phai
     * co gia tri; {@code AuthService} tra 400 voi thong bao chung neu thieu ca
     * hai.
     *
     * <p>Dinh dang {@code phoneNumber} duoc kiem tra trong service thay vi bang
     * {@code @Pattern}: client cu gui gia tri nguoi dung nhap vao truong nay,
     * ma gia tri do co the la email.
     */
    public record LoginRequest(

            String phoneNumber,

            String email,

            @NotBlank(message = "Mật khẩu không được để trống")
            String password

    ) {

        /** Dinh danh da chon: email neu co, nguoc lai so dien thoai. */
        public String resolvedIdentifier() {
            if (email != null && !email.isBlank()) {
                return email;
            }
            return phoneNumber;
        }
    }

    public record LoginResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds
    ) {}

    public record RefreshRequest(

            @NotBlank(message = "Refresh Token không được để trống")
            String refreshToken

    ) {}
}
