package com.doan.studyy.data.model;

import androidx.annotation.NonNull;

import com.doan.studyy.core.utils.JsonUtils;

import org.json.JSONObject;

import java.util.List;

/**
 * Ket qua {@code POST /auth/totp/confirm}.
 *
 * <p>{@link #getRecoveryCodes()} chi tra ve **dung mot lan**. App phai hien
 * cho nguoi dung luu lai (chep, chup man hinh, luu vao trinh quan ly mat khau)
 * truoc khi roi man hinh, vi server chi luu hash BCrypt.
 */
public final class TotpConfirmResult {

    private final boolean totpEnabled;
    private final boolean phoneVerified;
    private final List<String> recoveryCodes;

    public TotpConfirmResult(boolean totpEnabled, boolean phoneVerified, @NonNull List<String> recoveryCodes) {
        this.totpEnabled = totpEnabled;
        this.phoneVerified = phoneVerified;
        this.recoveryCodes = recoveryCodes;
    }

    @NonNull
    public static TotpConfirmResult fromJson(@NonNull JSONObject json) {
        return new TotpConfirmResult(
                JsonUtils.optBoolean(json, "totpEnabled", false),
                JsonUtils.optBoolean(json, "phoneVerified", false),
                JsonUtils.optStringList(json, "recoveryCodes")
        );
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
        return recoveryCodes;
    }

    public boolean hasRecoveryCodes() {
        return !recoveryCodes.isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        return "TotpConfirmResult{totpEnabled=" + totpEnabled
                + ", phoneVerified=" + phoneVerified
                + ", recoveryCodes=" + recoveryCodes.size()
                + '}';
    }
}
