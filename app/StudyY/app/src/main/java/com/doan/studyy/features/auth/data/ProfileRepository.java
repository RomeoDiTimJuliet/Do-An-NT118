package com.doan.studyy.features.auth.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.model.User;

public class ProfileRepository extends BaseRepository {

    public ProfileRepository() {
        super();
    }

    /**
     * Lấy thông tin hồ sơ người dùng đang đăng nhập (GET /auth/me)
     */
    @NonNull
    public ApiCall<User> getProfile() {
        return com.doan.studyy.data.repository.AuthRepository.get().me();
    }

    /**
     * Đăng xuất tài khoản hiện tại và xóa token cục bộ (POST /auth/logout)
     */
    @NonNull
    public ApiCall<Void> logout() {
        return com.doan.studyy.data.repository.AuthRepository.get().logout();
    }

    /** Đổi số điện thoại, cần mã TOTP (PUT /users/me/phone) */
    @NonNull
    public ApiCall<User> changePhone(@NonNull String newPhone, @NonNull String code) {
        return com.doan.studyy.data.repository.AuthRepository.get().changePhone(newPhone, code);
    }

    /** Liên kết Google, chỉ làm được một lần (POST /users/me/google) */
    @NonNull
    public ApiCall<User> linkGoogle(@NonNull String idToken) {
        return com.doan.studyy.data.repository.AuthRepository.get().linkGoogle(idToken);
    }

    /**
     * Đổi mật khẩu khi đang đăng nhập (POST /auth/password/change)
     */
    @NonNull
    public ApiCall<Void> changePassword(
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String currentPassword,
            @Nullable String totpCode
    ) {
        return com.doan.studyy.data.repository.AuthRepository.get()
                .changePassword(newPassword, confirmPassword, currentPassword, totpCode);
    }

    /**
     * Sửa họ và tên của chính mình (PUT /users/me)
     *
     * <p>Server trả về hồ sơ đầy đủ sau khi lưu, nên UI lấy tên từ kết quả chứ
     * không giữ chuỗi người dùng vừa gõ: server trim khoảng trắng và gộp
     * khoảng trắng giữa các từ, hai giá trị có thể khác nhau.
     */
    @NonNull
    public ApiCall<User> updateProfile(
            @NonNull String lastName,
            @NonNull String firstName
    ) {
        return com.doan.studyy.data.repository.AuthRepository.get()
                .updateProfile(lastName, firstName);
    }

    /** Đặt ảnh đại diện (PUT /users/me/avatar), trả về hồ sơ mới. */
    @NonNull
    public ApiCall<User> uploadAvatar(@NonNull byte[] jpeg) {
        return com.doan.studyy.data.repository.AuthRepository.get().uploadAvatar(jpeg);
    }

    /** Bỏ ảnh đại diện (DELETE /users/me/avatar). */
    @NonNull
    public ApiCall<User> deleteAvatar() {
        return com.doan.studyy.data.repository.AuthRepository.get().deleteAvatar();
    }

    /**
     * Xóa vĩnh viễn tài khoản đang đăng nhập (DELETE /users/me)
     */
    @NonNull
    public ApiCall<Void> deleteAccount(@Nullable String password) {
        return com.doan.studyy.data.repository.AuthRepository.get()
                .deleteAccount(password);
    }
}
