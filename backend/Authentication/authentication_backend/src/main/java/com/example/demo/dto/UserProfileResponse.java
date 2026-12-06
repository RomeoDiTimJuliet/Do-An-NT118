package com.example.demo.dto;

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
