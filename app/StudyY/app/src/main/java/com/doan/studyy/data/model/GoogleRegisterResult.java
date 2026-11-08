package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.utils.JsonUtils;

import org.json.JSONObject;

import java.util.List;

/**
 * Ket qua buoc 3 cua dang nhap Google
 * ({@code POST /auth/oauth/google/phone/confirm}).
 *
 * <p>Day la lan duy nhat app nhan duoc {@link #getRecoveryCodes()} — phai
 * hien cho nguoi dung luu lai truoc khi roi man hinh.
 */
public final class GoogleRegisterResult {

    @Nullable private final AuthSession session;
    private final boolean totpEnabled;
    private final boolean phoneVerified;
    private final List<String> recoveryCodes;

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

    @NonNull
    public static GoogleRegisterResult fromJson(@NonNull JSONObject json) {
        JSONObject sessionJson = JsonUtils.optObject(json, "session");
        return new GoogleRegisterResult(
                sessionJson == null ? null : AuthSession.fromJson(sessionJson),
                JsonUtils.optBoolean(json, "totpEnabled", false),
                JsonUtils.optBoolean(json, "phoneVerified", false),
                JsonUtils.optStringList(json, "recoveryCodes")
        );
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
        return recoveryCodes;
    }

    public boolean hasRecoveryCodes() {
        return !recoveryCodes.isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        return "GoogleRegisterResult{hasSession=" + hasSession()
                + ", totpEnabled=" + totpEnabled
                + ", recoveryCodes=" + recoveryCodes.size()
                + '}';
    }
}
