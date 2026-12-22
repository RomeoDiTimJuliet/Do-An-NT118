package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.List;

public final class TotpDTO {

    private TotpDTO() {}

    /**
     * Yeu cau cap lai secret TOTP (dung khi nguoi dung da dang ky nhung
     * chua kip quet QR, hoac muon thiet lap lai truoc khi xac nhan).
     */
    public record TotpSetupRequest(

            @NotBlank(message = "Số điện thoại không được để trống")
            @Pattern(
                    regexp = "^0[35789]\\d{8}$",
                    message = "Số điện thoại không hợp lệ"
            )
            String phoneNumber,

            @NotBlank(message = "Mật khẩu không được để trống")
            String password

    ) {
    }

    /**
     * Thong tin de app hien QR code cho Google Authenticator.
     *
     * otpauthUri da chua secret, app chi can render QR tu URI nay.
     * secret tra ve rieng de nguoi dung co the nhap tay neu camera loi.
     */
    public record TotpSetupResponse(
            Long userId,
            String phoneNumber,
            String secret,
            String otpauthUri,
            String issuer,
            String algorithm,
            int digits,
            int periodSeconds
    ) {
    }

    public record TotpConfirmRequest(

            @NotBlank(message = "Số điện thoại không được để trống")
            @Pattern(
                    regexp = "^0[35789]\\d{8}$",
                    message = "Số điện thoại không hợp lệ"
            )
            String phoneNumber,

            @NotBlank(message = "Mã xác thực không được để trống")
            @Pattern(
                    regexp = "\\d{6}",
                    message = "Mã xác thực phải gồm đúng 6 chữ số"
            )
            String code

    ) {
    }

    /**
     * recoveryCodes chi tra ve DUY NHAT MOT LAN trong response nay.
     * Server chi luu BCrypt hash, khong the hien thi lai.
     */
    public record TotpConfirmResponse(
            boolean totpEnabled,
            boolean phoneVerified,
            List<String> recoveryCodes
    ) {
    }
}
