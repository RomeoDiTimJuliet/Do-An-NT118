package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * Kết quả bước 3 của đăng nhập Google
 * ({@code POST /auth/oauth/google/phone/confirm}).
 *
 * <p>Đây là lần duy nhất app nhận được {@link #getRecoveryCodes()} — phải
 * hiện cho người dùng lưu lại trước khi rời màn hình.
 */
public final class GoogleRegisterResult {

    @SerializedName("session")
    @Nullable
    private AuthSession session;

    @SerializedName("totpEnabled")
    private boolean totpEnabled;

    @SerializedName("phoneVerified")
    private boolean phoneVerified;

    @SerializedName("recoveryCodes")
    @Nullable
    private List<String> recoveryCodes;

    /** Gson cần constructor rỗng. */
    public GoogleRegisterResult() {
    }

    public GoogleRegisterResult(
            @Nullable AuthSession session,
            boolean totpEnabled,
            boolean phoneVerified,
            @NonNull List<String> recoveryCodes
    ) {
        this.session = session;
        this.totpEnabled = totpEnabled;
        this.phoneVerified = phoneVerified;
        this.recoveryCodes = recoveryCodes;
    }

    /** Phiên đăng nhập thật; null nếu backend không trả về. */
    @Nullable
    public AuthSession getSession() {
        return session;
    }

    public boolean hasSession() {
        return session != null && !session.isEmpty();
    }

    public boolean isTotpEnabled() {
        return totpEnabled;
    }

    public boolean isPhoneVerified() {
        return phoneVerified;
    }

    /** 10 mã khôi phục, mỗi mã dùng một lần. */
    @NonNull
    public List<String> getRecoveryCodes() {
        return recoveryCodes == null ? Collections.emptyList() : recoveryCodes;
    }

    public boolean hasRecoveryCodes() {
        return !getRecoveryCodes().isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        return "GoogleRegisterResult{hasSession=" + hasSession()
                + ", totpEnabled=" + totpEnabled
                + ", recoveryCodes=" + getRecoveryCodes().size()
                + '}';
    }
}
