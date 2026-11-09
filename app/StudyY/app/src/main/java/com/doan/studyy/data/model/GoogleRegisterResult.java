package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * Ket qua buoc 3 cua dang nhap Google
 * ({@code POST /auth/oauth/google/phone/confirm}).
 *
 * <p>Day la lan duy nhat app nhan duoc {@link #getRecoveryCodes()} — phai
 * hien cho nguoi dung luu lai truoc khi roi man hinh.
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

    /** Gson can constructor rong. */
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

    /** Phien dang nhap that; null neu backend khong tra ve. */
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

    /** 10 ma khoi phuc, moi ma dung mot lan. */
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
