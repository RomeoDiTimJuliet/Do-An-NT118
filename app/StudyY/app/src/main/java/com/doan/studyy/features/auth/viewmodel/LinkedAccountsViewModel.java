package com.doan.studyy.features.auth.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.R;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.utils.ValidationUtils;
import com.doan.studyy.data.model.User;
import com.doan.studyy.features.auth.data.ProfileRepository;

/**
 * Màn "Tài khoản liên kết": đổi số điện thoại (cần mã TOTP) và liên kết Google.
 *
 * <p>Quy tắc "đã liên kết Google thì không đổi được" do backend quyết định;
 * app chỉ ẩn nút khi {@link User#isGoogleLinked()} là true.
 */
public final class LinkedAccountsViewModel extends AuthViewModel {

    private final ProfileRepository repository = new ProfileRepository();

    private final MutableLiveData<User> userLiveData = new MutableLiveData<>();
    private final MutableLiveData<Resource<User>> loadState = new MutableLiveData<>();
    private final MutableLiveData<Resource<User>> phoneState = new MutableLiveData<>();
    private final MutableLiveData<Resource<User>> googleState = new MutableLiveData<>();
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
    public LiveData<Resource<User>> getPhoneState() {
        return phoneState;
    }

    @NonNull
    public LiveData<Resource<User>> getGoogleState() {
        return googleState;
    }

    /** Resource string của lỗi nhập liệu; null khi không có. */
    @NonNull
    public LiveData<Integer> getLocalError() {
        return localError;
    }

    public void load() {
        if (userLiveData.getValue() != null) {
            return;
        }
        execute(repository.getProfile().andThen(this::apply), loadState);
    }

    public void changePhone(@Nullable String newPhone, @Nullable String code) {

        Integer error = phoneError(newPhone, code);

        if (error != null) {
            localError.setValue(error);
            return;
        }

        localError.setValue(null);

        execute(repository.changePhone(newPhone.trim(), code.trim()).andThen(this::apply),
                phoneState);
    }

    public void linkGoogle(@NonNull String idToken) {
        execute(repository.linkGoogle(idToken).andThen(this::apply), googleState);
    }

    /**
     * Kiểm tra phía client để báo lỗi ngay; backend vẫn kiểm tra lại.
     *
     * @return resource id của lỗi, hoặc {@code null} nếu hợp lệ
     */
    @Nullable
    static Integer phoneError(@Nullable String newPhone, @Nullable String code) {

        if (newPhone == null || !ValidationUtils.isValidVietnamesePhoneNumber(newPhone.trim())) {
            return R.string.msg_auth_linked_phone_invalid;
        }

        if (code == null || !code.trim().matches("\\d{6}")) {
            return R.string.msg_auth_linked_code_invalid;
        }

        return null;
    }

    private void apply(@Nullable User user) {
        if (user != null) {
            userLiveData.postValue(user);
        }
    }
}
