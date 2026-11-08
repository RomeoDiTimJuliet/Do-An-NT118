package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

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
