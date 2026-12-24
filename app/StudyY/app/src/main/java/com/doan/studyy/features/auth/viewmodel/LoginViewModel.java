package com.doan.studyy.features.auth.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.PasskeyOptions;
import com.doan.studyy.data.repository.AuthRepository;
import com.doan.studyy.features.auth.data.LoginRepository;

public class LoginViewModel extends AuthViewModel {
    //create a new instance of LoginRepository
    private final LoginRepository loginRepository = new LoginRepository();

    private final MutableLiveData<Resource<AuthSession>> loginState = new MutableLiveData<>();
    private final MutableLiveData<Boolean> passwordEmptyError = new MutableLiveData<>();

    public LiveData<Resource<AuthSession>> getLoginState() {
        return loginState;
    }

    public LiveData<Boolean> getPasswordEmptyError() {
        return passwordEmptyError;
    }

    // Nhận username/password từ UI, kiểm tra định dạng và gửi request đăng nhập
    public void login(String username, String password) {
        // Kiểm tra định dạng username (SĐT hoặc Gmail)
        if (!validateUsername(username)) {
            return;
        }

        // Kiểm tra mật khẩu không được để trống
        if (password == null || password.isEmpty()) {
            passwordEmptyError.setValue(true);
            return;
        }
        passwordEmptyError.setValue(false);

        // Gọi xuống Repository để xử lý đăng nhập trên luồng nền
        execute(loginRepository.login(username, password), loginState);
    }

    // ------------------------------------------------------------------ google

    /** Trạng thái dùng chung cho cả đăng nhập thường và đăng nhập Google. */
    private final MutableLiveData<Resource<GoogleLoginResult>> googleState =
            new MutableLiveData<>();

    /**
     * ID token Google vừa lấy được.
     *
     * <p>Giữ ở ViewModel chứ không ở Fragment: khi màn hình xoay hoặc bị tạo
     * lại giữa lúc đợi token, Fragment mới sẽ mất biến và báo "phiên đăng nhập
     * Google đã hết" dù người dùng vừa chọn tài khoản xong.
     */
    @Nullable
    private String googleIdToken;

    /** Ghi nhớ token để màn hình hoàn tất dùng lại sau khi Fragment tạo lại. */
    public void rememberGoogleIdToken(@NonNull String idToken) {
        this.googleIdToken = idToken;
    }

    /** Token đã lấy được, hoặc null. */
    @Nullable
    public String rememberedGoogleIdToken() {
        return googleIdToken;
    }

    /** Đã dùng token: không dùng lại lần nữa. */
    public void forgetGoogleIdToken() {
        this.googleIdToken = null;
    }

    @NonNull
    public LiveData<Resource<GoogleLoginResult>> getGoogleState() {
        return googleState;
    }

    /**
     * Đổi Google ID token thành phiên StudyY.
     *
     * <p>Kết quả có thể là: có phiên (vào thẳng trang chủ), hoặc linkToken +
     * nextStep (phải qua màn hình hoàn tất).
     */
    public void loginWithGoogle(@NonNull String idToken) {
        execute(AuthRepository.get().loginWithGoogle(idToken), googleState);
    }

    // ----------------------------------------------------------------- passkey

    /** Bước 1: xin challenge từ server. */
    private final MutableLiveData<Resource<PasskeyOptions>> passkeyOptionsState =
            new MutableLiveData<>();

    /** Bước 3: gửi chữ ký lên server, nhận phiên. */
    private final MutableLiveData<Resource<AuthSession>> passkeyLoginState =
            new MutableLiveData<>();

    /**
     * Options chưa được UI dùng. Chỉ giao một lần: xoay màn hình sẽ observe lại
     * trạng thái SUCCESS cũ, nhưng không được mở bảng chọn mã khóa lần nữa.
     */
    @Nullable
    private volatile PasskeyOptions pendingPasskeyOptions;

    @NonNull
    public LiveData<Resource<PasskeyOptions>> getPasskeyOptionsState() {
        return passkeyOptionsState;
    }

    @NonNull
    public LiveData<Resource<AuthSession>> getPasskeyLoginState() {
        return passkeyLoginState;
    }

    /** {@code POST /auth/passkeys/login/options}. */
    public void startPasskeyLogin() {
        pendingPasskeyOptions = null;
        execute(AuthRepository.get().passkeyLoginOptions()
                        .andThen(options -> pendingPasskeyOptions = options),
                passkeyOptionsState);
    }

    /** Lấy options một lần duy nhất; lần sau trả null. */
    @Nullable
    public PasskeyOptions takePasskeyOptions() {
        PasskeyOptions options = pendingPasskeyOptions;
        pendingPasskeyOptions = null;
        return options;
    }

    /** {@code POST /auth/passkeys/login/finish}; tự lưu token khi thành công. */
    public void finishPasskeyLogin(@NonNull String requestId, @NonNull String credentialJson) {
        execute(AuthRepository.get().passkeyLoginFinish(requestId, credentialJson),
                passkeyLoginState);
    }
}
