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

    /** Trang thai dung chung cho ca dang nhap thuong va dang nhap Google. */
    private final MutableLiveData<Resource<GoogleLoginResult>> googleState =
            new MutableLiveData<>();

    /**
     * ID token Google vua lay duoc.
     *
     * <p>Giu o ViewModel chu khong o Fragment: khi man hinh xoay hoac bi tao
     * lai giua luc doi token, Fragment moi se mat bien va bao "phien dang nhap
     * Google da het" du nguoi dung vua chon tai khoan xong.
     */
    @Nullable
    private String googleIdToken;

    /** Ghi nho token de man hinh hoan tat dung lai sau khi Fragment tao lai. */
    public void rememberGoogleIdToken(@NonNull String idToken) {
        this.googleIdToken = idToken;
    }

    /** Token da lay duoc, hoac null. */
    @Nullable
    public String rememberedGoogleIdToken() {
        return googleIdToken;
    }

    /** Da dung token: khong dung lai lan nua. */
    public void forgetGoogleIdToken() {
        this.googleIdToken = null;
    }

    @NonNull
    public LiveData<Resource<GoogleLoginResult>> getGoogleState() {
        return googleState;
    }

    /**
     * Doi Google ID token thanh phien StudyY.
     *
     * <p>Ket qua co the la: co phien (vao thang trang chu), hoac linkToken +
     * nextStep (phai qua man hinh hoan tat).
     */
    public void loginWithGoogle(@NonNull String idToken) {
        execute(AuthRepository.get().loginWithGoogle(idToken), googleState);
    }

    // ----------------------------------------------------------------- passkey

    /** Buoc 1: xin challenge tu server. */
    private final MutableLiveData<Resource<PasskeyOptions>> passkeyOptionsState =
            new MutableLiveData<>();

    /** Buoc 3: gui chu ky len server, nhan phien. */
    private final MutableLiveData<Resource<AuthSession>> passkeyLoginState =
            new MutableLiveData<>();

    /**
     * Options chua duoc UI dung. Chi giao mot lan: xoay man hinh se observe lai
     * trang thai SUCCESS cu, nhung khong duoc mo bang chon ma khoa lan nua.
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

    /** Lay options mot lan duy nhat; lan sau tra null. */
    @Nullable
    public PasskeyOptions takePasskeyOptions() {
        PasskeyOptions options = pendingPasskeyOptions;
        pendingPasskeyOptions = null;
        return options;
    }

    /** {@code POST /auth/passkeys/login/finish}; tu luu token khi thanh cong. */
    public void finishPasskeyLogin(@NonNull String requestId, @NonNull String credentialJson) {
        execute(AuthRepository.get().passkeyLoginFinish(requestId, credentialJson),
                passkeyLoginState);
    }
}
