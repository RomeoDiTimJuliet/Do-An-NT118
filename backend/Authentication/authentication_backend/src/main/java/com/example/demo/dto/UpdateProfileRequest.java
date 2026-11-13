package com.example.demo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Yeu cau sua ho so ({@code PUT /api/v1/users/me}).
 *
 * <p>Chi cho sua ho va ten. So dien thoai, email va mat khau la dinh danh
 * dang nhap nen KHONG sua o day:
 * <ul>
 *   <li>So dien thoai doi duoc thi phai xac minh lai qua TOTP — chua co
 *       luong do.</li>
 *   <li>Email la dinh danh dang nhap thu hai, doi phai xac minh.</li>
 *   <li>Mat khau co endpoint rieng {@code /auth/password/change}.</li>
 * </ul>
 *
 * <p><b>Cho phep chuoi rong</b>: tai khoan tao bang Google co the khong co
 * ten (backend luu {@code ""}), nen bat buoc khong rong se lam ho khong sua
 * duoc ten. Du lieu nhap tu app thi luon gui ca hai truong — truong nao
 * khong doi thi gui gia tri hien tai.
 */
public record UpdateProfileRequest(

        @NotNull(message = "Họ không được để trống")
        @Size(max = 100, message = "Họ không được vượt quá 100 ký tự")
        @Pattern(
                regexp = "^\\s*$|^\\s*[\\p{L}\\p{M}][\\p{L}\\p{M} .'-]*$",
                message = "Họ chứa ký tự không hợp lệ"
        )
        String lastName,

        @NotNull(message = "Tên không được để trống")
        @Size(max = 100, message = "Tên không được vượt quá 100 ký tự")
        @Pattern(
                regexp = "^\\s*$|^\\s*[\\p{L}\\p{M}][\\p{L}\\p{M} .'-]*$",
                message = "Tên chứa ký tự không hợp lệ"
        )
        String firstName

) {
}