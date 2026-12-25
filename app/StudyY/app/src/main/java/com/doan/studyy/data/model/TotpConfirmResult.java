package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * Kết quả {@code POST /auth/totp/confirm}.
 *
 * <p>{@link #getRecoveryCodes()} chỉ trả về **đúng một lần**. App phải hiện
 * cho người dùng lưu lại (chép, chụp màn hình, lưu vào trình quản lý mật khẩu)
 * trước khi rời màn hình, vì server chỉ lưu hash BCrypt.
 */
public final class TotpConfirmResult {

    @SerializedName("totpEnabled")
    private boolean totpEnabled;

    @SerializedName("phoneVerified")
    private boolean phoneVerified;

    @SerializedName("recoveryCodes")
    @Nullable
    private List<String> recoveryCodes;

    /** Gson cần constructor rỗng. */
    public TotpConfirmResult() {
    }

    public TotpConfirmResult(boolean totpEnabled, boolean phoneVerified, @NonNull List<String> recoveryCodes) {
        this.totpEnabled = totpEnabled;
        this.phoneVerified = phoneVerified;
        this.recoveryCodes = recoveryCodes;
    }

    public boolean isTotpEnabled() {
        return totpEnabled;
    }

    public boolean isPhoneVerified() {
        return phoneVerified;
    }

    /** 10 mã khôi phục, mỗi mã dùng được một lần. */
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
        return "TotpConfirmResult{totpEnabled=" + totpEnabled
                + ", phoneVerified=" + phoneVerified
                + ", recoveryCodes=" + getRecoveryCodes().size()
                + '}';
    }
}
