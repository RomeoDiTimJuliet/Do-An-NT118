package com.doan.studyy.features.auth.viewmodel;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.User;
import com.doan.studyy.features.auth.data.ProfileRepository;
import com.doan.studyy.features.flashcard.data.ImageCompressor;

/**
 * Màn hồ sơ cá nhân.
 *
 * <p>Dữ liệu lấy thật từ {@code GET /auth/me}; sửa tên gọi thật
 * {@code PUT /users/me}. Trước đây {@code updateName()} chỉ đổi giá trị trong
 * bộ nhớ nên thoát màn hình là mất, và lần mở sau lại thấy tên cũ.
 */
public class ProfileViewModel extends AuthViewModel {

    private final ProfileRepository profileRepository = new ProfileRepository();

    private final MutableLiveData<String> nameLiveData = new MutableLiveData<>("");
    private final MutableLiveData<String> emailLiveData = new MutableLiveData<>("");
    private final MutableLiveData<String> initialsLiveData = new MutableLiveData<>(calculateInitials(""));
    private final MutableLiveData<Boolean> nameChangedLiveData = new MutableLiveData<>(false);

    // LiveData trạng thái gọi API từ Repository
    private final MutableLiveData<Resource<User>> profileState = new MutableLiveData<>();
    private final MutableLiveData<Resource<User>> updateState = new MutableLiveData<>();
    private final MutableLiveData<Resource<User>> avatarState = new MutableLiveData<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final MutableLiveData<Resource<Void>> logoutState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> changePasswordState = new MutableLiveData<>();

    /** Hồ sơ gần nhất từ server; cần để tách họ/tên khi người dùng gõ một chuỗi. */
    @Nullable
    private User currentUser;

    public LiveData<String> getNameLiveData() { return nameLiveData; }
    public LiveData<String> getEmailLiveData() { return emailLiveData; }
    public LiveData<String> getInitialsLiveData() { return initialsLiveData; }
    public LiveData<Boolean> getNameChangedLiveData() { return nameChangedLiveData; }

    public LiveData<Resource<User>> getProfileState() { return profileState; }
    public LiveData<Resource<User>> getUpdateState() { return updateState; }
    public LiveData<Resource<User>> getAvatarState() { return avatarState; }
    public LiveData<Resource<Void>> getLogoutState() { return logoutState; }
    public LiveData<Resource<Void>> getChangePasswordState() { return changePasswordState; }

    /** Hồ sơ hiện tại, null khi chưa tải xong. */
    @Nullable
    public User getCurrentUser() {
        return currentUser;
    }

    // Gọi API lấy thông tin người dùng đang đăng nhập từ DB
    public void loadProfile() {
        execute(profileRepository.getProfile().andThen(this::applyUser), profileState);
    }

    // Đăng xuất tài khoản
    public void logout() {
        // Gỡ token FCM trước khi xoá phiên: sau đó máy này không còn nhận thông báo của tài khoản.
        new Thread(() -> {
            com.doan.studyy.features.notifications.tracking.DeviceRegistrar.unregisterBlocking();
            main.post(() -> execute(profileRepository.logout(), logoutState));
        }, "logout").start();
    }

    // Đổi mật khẩu khi đang đăng nhập
    public void changePassword(String newPassword, String confirmPassword,
                               @Nullable String currentPassword, @Nullable String totpCode) {
        execute(profileRepository.changePassword(newPassword, confirmPassword, currentPassword, totpCode),
                changePasswordState);
    }

    /**
     * Nén ảnh vuông đã cắt (việc nặng, chạy nền) rồi tải lên ({@code PUT /users/me/avatar}).
     * Kết quả báo qua {@link #getAvatarState()}; ảnh hiển thị lấy từ server, không giữ bitmap cục bộ.
     */
    public void uploadAvatar(@NonNull Bitmap square) {
        avatarState.setValue(Resource.loading());
        new Thread(() -> {
            byte[] jpeg = ImageCompressor.compress(square);
            main.post(() -> {
                if (jpeg == null) {
                    avatarState.setValue(Resource.error(new ApiException(
                            ApiException.Kind.UNKNOWN, 0,
                            "Không đọc được ảnh này hoặc ảnh quá lớn. Hãy chọn ảnh khác.")));
                    return;
                }
                execute(profileRepository.uploadAvatar(jpeg).andThen(this::applyUser), avatarState);
            });
        }, "studyy-avatar-compress").start();
    }

    /** Bỏ ảnh tải lên, quay về chữ cái đầu. */
    public void deleteAvatar() {
        execute(profileRepository.deleteAvatar().andThen(this::applyUser), avatarState);
    }

    /**
     * Lưu tên mới lên server ({@code PUT /users/me}).
     *
     * <p>Màn hồ sơ chỉ có <strong>một</strong> ô tên, còn backend lưu hai trường họ và tên.
     * Tách theo từ đầu tiên: {@code "Nguyễn Văn An"} → họ {@code "Nguyễn"},
     * tên {@code "Văn An"}. Ghép lại đúng bằng chuỗi ban đầu nên sửa nhiều lần
     * liên tiếp không làm tên bị trôi.
     *
     * <p>Không tự cắt chuỗi ở đây để "cho đẹp": server mới là nơi trim và gộp
     * khoảng trắng, và giá trị hiển thị lấy từ response của server.
     */
    public void updateName(@NonNull String newName) {

        String lastName = lastNameOf(newName);
        String firstName = firstNameOf(newName);

        execute(
                profileRepository.updateProfile(lastName, firstName)
                        .andThen(this::applyUser),
                updateState
        );
    }

    /**
     * Tách phần họ khỏi một chuỗi tên đầy đủ.
     *
     * <p>Chuỗi chỉ có một từ thì coi là tên riêng: họ để rỗng, vì
     * {@link User#getDisplayName()} ghép {@code họ + " " + tên} nên họ rỗng vẫn
     * hiển thị đúng.
     */
    @NonNull
    static String lastNameOf(@Nullable String fullName) {
        String normalized = normalize(fullName);
        int space = normalized.indexOf(' ');
        return space < 0 ? "" : normalized.substring(0, space);
    }

    /** Phần còn lại sau từ đầu tiên; rỗng khi tên chỉ có một từ. */
    @NonNull
    static String firstNameOf(@Nullable String fullName) {
        String normalized = normalize(fullName);
        int space = normalized.indexOf(' ');
        return space < 0 ? normalized : normalized.substring(space + 1);
    }

    @NonNull
    private static String normalize(@Nullable String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    /** Đẩy hồ sơ từ server vào các LiveData hiển thị. */
    private void applyUser(@Nullable User user) {

        if (user == null) {
            return;
        }

        currentUser = user;

        String displayName = user.getDisplayName();
        String contact = (user.getEmail() != null && !user.getEmail().isEmpty())
                ? user.getEmail()
                : (user.getPhoneNumber() != null ? user.getPhoneNumber() : "");

        nameLiveData.postValue(displayName);
        initialsLiveData.postValue(user.getInitials());
        emailLiveData.postValue(contact);

        nameChangedLiveData.postValue(false);
    }

    // Compute 2-character uppercase initials from full name
    private static String calculateInitials(String name) {
        if (name == null || name.trim().isEmpty()) return "";
        String[] parts = name.trim().split("\\s+");
        return (parts.length == 1
                ? parts[0].substring(0, Math.min(2, parts[0].length()))
                : "" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }
}