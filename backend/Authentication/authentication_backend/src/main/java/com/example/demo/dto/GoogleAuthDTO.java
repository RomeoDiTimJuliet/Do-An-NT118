package com.example.demo.dto;

import com.example.demo.dto.AuthDTO.LoginResponse;
import com.example.demo.dto.TotpDTO.TotpSetupResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class GoogleAuthDTO {

    private GoogleAuthDTO() {}

    /**
     * Thong tin tai khoan Google da xac minh, tra ve cho app de hien thi
     * o man hinh lien ket so dien thoai.
     */
    public record GoogleAccount(
            Long userId,
            String fullName,
            String email,
            String phoneNumber,
            String avatarUrl
    ) {
    }

    /**
     * Yeu cau dang nhap bang Google (luong Credential Manager - Flow A).
     *
     * idToken la chuoi JWT do Google phat hanh cho app Android. Server
     * xac minh chu ky + audience truoc khi tin bat ky truong nao ben trong.
     */
    public record GoogleLoginRequest(

            @NotBlank(message = "Thiếu mã đăng nhập Google")
            String idToken

    ) {
    }

    /**
     * Ket qua buoc 1 cua dang nhap Google.
     *
     * Co dung hai kha nang:
     *
     *  A. Tai khoan da co so dien thoai va da xac minh TOTP
     *     -> onboardingRequired = false, session != null
     *
     *  B. Tai khoan Google chua hoan tat dang ky
     *     -> onboardingRequired = true, linkToken != null, session = null
     *        nextStep = "PHONE" (chua co so dien thoai)
     *                 | "TOTP"  (da co so dien thoai, chua quet QR)
     *
     * Khong bao gio tra ve ca hai cung luc.
     */
    public record GoogleLoginResponse(
            boolean onboardingRequired,
            String nextStep,
            String linkToken,
            long linkTokenExpiresInSeconds,
            GoogleAccount account,
            LoginResponse session
    ) {
    }

    /**
     * Buoc 2 cua dang nhap Google: gan so dien thoai cho tai khoan vua tao.
     *
     * Bat buoc theo nghiep vu ("Bat buoc lien ket SDT sau khi dang nhap
     * Google") vi so dien thoai la dinh danh dang nhap duy nhat cua StudyY.
     *
     * linkToken la token ngan han (15 phut) do buoc 1 tra ve.
     */
    public record GooglePhoneLinkRequest(

            @NotBlank(message = "Thiếu phiên liên kết")
            String linkToken,

            @NotBlank(message = "Số điện thoại không được để trống")
            @Size(max = 20)
            @Pattern(
                    regexp = "^0[35789]\\d{8}$",
                    message = "Số điện thoại không hợp lệ"
            )
            String phoneNumber,

            // Tuy chon: cho phep nguoi dung sua lai ten lay tu Google
            @Size(max = 100)
            String lastName,

            @Size(max = 100)
            String firstName

    ) {
    }

    /**
     * Ket qua buoc 2 cua dang nhap Google: da gan so dien thoai va da
     * sinh khoa TOTP de nguoi dung quet QR.
     *
     * Tai khoan CHUA duoc kich hoat o buoc nay - phai xac nhan ma TOTP
     * o buoc 3 thi moi co phien dang nhap.
     */
    public record GooglePhoneLinkResponse(
            Long userId,
            String phoneNumber,
            TotpSetupResponse totp
    ) {
    }

    /**
     * Yeu cau lay lai ma QR TOTP khi nguoi dung dang nhap Google da lien ket
     * so dien thoai nhung thoat giua buoc quet ma.
     *
     * Chi can linkToken: tai khoan da duoc Google xac minh danh tinh, va
     * token nay chi song 15 phut.
     */
    public record GoogleTotpResumeRequest(

            @NotBlank(message = "Thiếu phiên liên kết")
            String linkToken

    ) {
    }

    /**
     * Buoc 3 cua dang nhap Google: xac nhan ma TOTP dau tien.
     *
     * Chi khi ma dung thi tai khoan moi duoc kich hoat va cap phien
     * dang nhap, dung nhu luong dang ky bang so dien thoai.
     */
    public record GooglePhoneConfirmRequest(

            @NotBlank(message = "Thiếu phiên liên kết")
            String linkToken,

            @NotBlank(message = "Vui lòng nhập mã xác thực")
            String code

    ) {
    }

    /**
     * Ket qua buoc 3: tai khoan da kich hoat va co phien dang nhap,
     * kem danh sach ma khoi phuc (chi hien thi mot lan).
     */
    public record GoogleRegisterResponse(
            LoginResponse session,
            boolean totpEnabled,
            boolean phoneVerified,
            java.util.List<String> recoveryCodes
    ) {
    }
}
