package com.doan.studyy.features.auth.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.User;
import com.doan.studyy.features.auth.data.ProfileRepository;

/**
 * Màn "Đổi mật khẩu".
 *
 * <p>Hai chế độ, quyết định bởi {@link User#hasPassword()}:
 * <ul>
 *   <li><b>Đổi mật khẩu</b>: tài khoản đã có mật khẩu, bắt buộc nhập mật khẩu
 *       hiện tại. Sai mật khẩu hiện tại thì backend trả 400 — đúng như mong đợi,
 *       không phải lỗi mạng.</li>
 *   <li><b>Đặt mật khẩu</b>: tài khoản tạo bằng Google chưa có mật khẩu. Ô mật
 *       khẩu hiện tại bị ẩn và body gửi {@code currentPassword = null} (Gson bỏ
 *       hẳn trường), backend hiểu là lần đặt đầu tiên.</li>
 * </ul>
 *
 * <p>Thành công thì backend thu hồi <strong>mọi phiên</strong> — người dùng phải đăng nhập
 * lại. Vì vậy {@link com.doan.studyy.features.auth.data.ProfileRepository}
 * xoá token cục bộ ngay trong chuỗi gọi, không phải chờ Fragment làm.
 */
public final class ChangePasswordViewModel extends AuthViewModel {

    /** Độ dài tối thiểu, khớp {@code ChangePasswordRequest.min} của backend. */
    private static final int MIN_LENGTH = 8;

    /** Độ dài tối đa, khớp {@code ChangePasswordRequest.max} của backend. */
    private static final int MAX_LENGTH = 72;

    private final ProfileRepository repository = new ProfileRepository();

    /** Tài khoản hiện tại; null khi chưa tải xong. */
    private final MutableLiveData<User> userLiveData = new MutableLiveData<>();

    private final MutableLiveData<Resource<User>> loadState = new MutableLiveData<>();

    private final MutableLiveData<Resource<Void>> submitState = new MutableLiveData<>();

    /** Lỗi kiểm tra phía client, hiện ngay dưới ô mật khẩu. */
    private final MutableLiveData<Integer> localError = new MutableLiveData<>();

    @NonNull
    public LiveData<User> getUserLiveData() {
        return userLiveData;
    }

    @NonNull
    public LiveData<Resource<User>> getLoadState() {
        return loadState;
    }

    @NonNull
    public LiveData<Resource<Void>> getSubmitState() {
        return submitState;
    }

    /** Resource string của lỗi client; null khi không có. */
    @NonNull
    public LiveData<Integer> getLocalError() {
        return localError;
    }

    /** True khi tài khoản đã có mật khẩu (phải nhập mật khẩu hiện tại). */
    public boolean requiresCurrentPassword() {
        User user = userLiveData.getValue();
        return user == null || user.hasPassword();
    }

    /** Tải hồ sơ để biết tài khoản đã có mật khẩu chưa. */
    public void load() {
        if (userLiveData.getValue() != null) {
            return;
        }
        execute(repository.getProfile().andThen(user -> {
            if (user != null) {
                userLiveData.postValue(user);
            }
        }), loadState);
    }

    /** Xóa lỗi client khi người dùng bắt đầu gõ lại. */
    public void clearLocalError() {
        if (localError.getValue() != null) {
            localError.setValue(null);
        }
    }

    /**
     * Kiểm tra và gửi yêu cầu đổi mật khẩu.
     *
     * <p>Kiểm tra phía client chỉ để báo lỗi ngay, không thay thế kiểm tra của
     * backend: quy tắc độ dài và "khác mật khẩu cũ" vẫn do server quyết định.
     */
    public void submit(
            @Nullable String currentPassword,
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String totpCode
    ) {

        Integer error = validate(currentPassword, newPassword, confirmPassword, totpCode);

        if (error != null) {
            localError.setValue(error);
            return;
        }

        localError.setValue(null);

        String current = requiresCurrentPassword() ? currentPassword : null;

        // Tài khoản Google chưa có mật khẩu phải kèm mã TOTP; tài khoản đã có
        // mật khẩu thì đã xác thực bằng mật khẩu hiện tại.
        String totp = requiresCurrentPassword() || totpCode == null ? null : totpCode.trim();

        execute(repository.changePassword(newPassword, confirmPassword, current, totp),
                submitState);
    }

    /**
     * Trả về resource string của lỗi đầu tiên, hoặc null nếu hợp lệ.
     */
    @Nullable
    private Integer validate(
            @Nullable String currentPassword,
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String totpCode
    ) {
        return validationError(
                requiresCurrentPassword(), currentPassword, newPassword, confirmPassword, totpCode);
    }

    /**
     * Quy tắc kiểm tra phía client, tách riêng để test được không cần Android.
     *
     * <p>Chỉ để báo lỗi ngay khi người dùng bấm Lưu. Quy tắc thật vẫn ở backend:
     * server mới biết mật khẩu cũ đúng hay không, và mới kiểm tra độ mạnh của
     * mật khẩu (nếu sau này đổi chính sách, app không phải phát hành lại).
     *
     * @return resource id của lỗi, hoặc {@code null} nếu đủ điều kiện gửi đi
     */
    @Nullable
    static Integer validationError(
            boolean requiresCurrent,
            @Nullable String currentPassword,
            @NonNull String newPassword,
            @NonNull String confirmPassword,
            @Nullable String totpCode
    ) {

        if (requiresCurrent && (currentPassword == null || currentPassword.isEmpty())) {
            return com.doan.studyy.R.string.msg_auth_current_password_required;
        }

        // Đặt mật khẩu lần đầu (tài khoản Google): bắt buộc mã TOTP 6 số.
        if (!requiresCurrent && (totpCode == null || !totpCode.trim().matches("\\d{6}"))) {
            return com.doan.studyy.R.string.msg_auth_linked_code_invalid;
        }

        if (newPassword.length() < MIN_LENGTH) {
            return com.doan.studyy.R.string.msg_auth_password_too_short;
        }

        if (newPassword.length() > MAX_LENGTH) {
            return com.doan.studyy.R.string.msg_auth_password_too_long;
        }

        if (!newPassword.equals(confirmPassword)) {
            return com.doan.studyy.R.string.msg_auth_password_not_match;
        }

        if (currentPassword != null && newPassword.equals(currentPassword)) {
            return com.doan.studyy.R.string.msg_auth_password_same_as_old;
        }

        return null;
    }
}