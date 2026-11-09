package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * Ket qua {@code POST /auth/totp/confirm}.
 *
 * <p>{@link #getRecoveryCodes()} chi tra ve **dung mot lan**. App phai hien
 * cho nguoi dung luu lai (chep, chup man hinh, luu vao trinh quan ly mat khau)
 * truoc khi roi man hinh, vi server chi luu hash BCrypt.
 */
public final class TotpConfirmResult {

    @SerializedName("totpEnabled")
    private boolean totpEnabled;

    @SerializedName("phoneVerified")
    private boolean phoneVerified;

    @SerializedName("recoveryCodes")
    @Nullable
    private List<String> recoveryCodes;

    /** Gson can constructor rong. */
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

    /** 10 ma khoi phuc, moi ma dung duoc mot lan. */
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
