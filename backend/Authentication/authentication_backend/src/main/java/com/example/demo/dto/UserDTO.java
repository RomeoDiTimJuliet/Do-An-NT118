package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class UserDTO {

    private UserDTO() {}

    public record AvatarData(String contentType, byte[] data, long version) {}

    /**
     * Thong tin ho so nguoi dung, dung cho GET /api/v1/auth/me
     * va man hinh Profile tren app.
     *
     * phoneNumber co the NULL trong mot khoang ngan: tai khoan Google vua
     * tao, chua lien ket so dien thoai. Binh thuong app chi nhan duoc
     * profile sau khi da lien ket xong.
     *
     * hasPassword = false voi tai khoan tao bang Google chua dat mat khau.
     * App dung co nay de hien "Dat mat khau" thay vi "Doi mat khau".
     *
     * avatarVersion: moc phien ban anh tu tai len (epoch millis), null = chua co.
     * App dung no lam khoa cache: doi la tai lai anh o GET /api/v1/users/{id}/avatar.
     * avatarUrl: anh Google khi nguoi dung chua tu tai anh len (co the null).
     */
    public record UserProfileResponse(
            Long id,
            String phoneNumber,
            String email,
            String firstName,
            String lastName,
            boolean phoneVerified,
            boolean totpEnabled,
            boolean hasPassword,
            boolean googleLinked,
            Long avatarVersion,
            String avatarUrl
    ) {
    }

    /**
     * Yeu cau sua ho so ({@code PUT /api/v1/users/me}).
     *
     * <p>Chi cho sua ho va ten. So dien thoai, email va mat khau la dinh danh
     * dang nhap nen KHONG sua o day:
     * <ul>
     *   <li>So dien thoai doi qua {@code PUT /users/me/phone} (can ma TOTP).</li>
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

    /** {@code PUT /api/v1/users/me/phone}: doi so dien thoai, can ma TOTP. */
    public record ChangePhoneRequest(

            @NotBlank(message = "Vui lòng nhập số điện thoại mới")
            String newPhone,

            @NotBlank(message = "Vui lòng nhập mã xác thực")
            String code

    ) {
    }

    /** {@code POST /api/v1/users/me/google}: lien ket Google bang ID token. */
    public record LinkGoogleRequest(

            @NotBlank(message = "Thiếu Google ID token")
            String idToken

    ) {
    }

    /**
     * Yeu cau xac nhan xoa tai khoan.
     *
     * password duoc de trong CHI khi tai khoan chua co mat khau (tao bang
     * Google). UserService tu choi mat khau rong neu tai khoan da co mat
     * khau, nen khong lam giam bao mat.
     */
    public record DeleteAccountRequest(

            @Size(max = 72, message = "Mật khẩu không được vượt quá 72 ký tự")
            String password

    ) {}
}
