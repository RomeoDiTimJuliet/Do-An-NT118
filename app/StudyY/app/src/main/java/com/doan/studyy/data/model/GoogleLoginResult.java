package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Ket qua buoc 1 cua dang nhap Google ({@code POST /auth/oauth/google}).
 *
 * <p>Co dung hai kha nang, khong bao gio ca hai cung luc:
 * <ul>
 *   <li>Tai khoan da hoan tat: {@link #isOnboardingRequired()} = false,
 *       {@link #getSession()} khac null — dang nhap duoc ngay.</li>
 *   <li>Tai khoan chua hoan tat: {@code onboardingRequired} = true,
 *       {@link #getLinkToken()} khac null, {@code session} = null —
 *       phai di tiep theo {@link #getNextStep()}.</li>
 * </ul>
 */
public final class GoogleLoginResult {

    /** Buoc tiep theo cho tai khoan Google chua hoan tat. */
    public static final String STEP_PHONE = "PHONE";
    public static final String STEP_TOTP = "TOTP";
    public static final String STEP_DONE = "DONE";

    @SerializedName("onboardingRequired")
    private boolean onboardingRequired;

    @SerializedName("nextStep")
    @Nullable
    private String nextStep = STEP_DONE;

    @SerializedName("linkToken")
    @Nullable
    private String linkToken;

    @SerializedName("linkTokenExpiresInSeconds")
    private long linkTokenExpiresInSeconds;

    @SerializedName("account")
    @Nullable
    private GoogleAccount account;

    @SerializedName("session")
    @Nullable
    private AuthSession session;

    /** Gson can constructor rong. */
    public GoogleLoginResult() {
    }

    public GoogleLoginResult(
            boolean onboardingRequired,
            @NonNull String nextStep,
            @Nullable String linkToken,
            long linkTokenExpiresInSeconds,
            @Nullable GoogleAccount account,
            @Nullable AuthSession session
    ) {
        this.onboardingRequired = onboardingRequired;
        this.nextStep = nextStep;
        this.linkToken = linkToken;
        this.linkTokenExpiresInSeconds = linkTokenExpiresInSeconds;
        this.account = account;
        this.session = session;
    }

    public boolean isOnboardingRequired() {
        return onboardingRequired;
    }

    /** {@code PHONE}, {@code TOTP} hoac {@code DONE}. */
    @NonNull
    public String getNextStep() {
        return nextStep == null || nextStep.isEmpty() ? STEP_DONE : nextStep;
    }

    public boolean needsPhoneLink() {
        return STEP_PHONE.equals(getNextStep());
    }

    public boolean needsTotpConfirm() {
        return STEP_TOTP.equals(getNextStep());
    }

    /** Phien lien ket song 15 phut; null khi tai khoan da hoan tat. */
    @Nullable
    public String getLinkToken() {
        return linkToken;
    }

    public long getLinkTokenExpiresInSeconds() {
        return linkTokenExpiresInSeconds;
    }

    /** Thong tin hien thi o man hinh lien ket so dien thoai. */
    @Nullable
    public GoogleAccount getAccount() {
        return account;
    }

    /** Chi khac null khi tai khoan da hoan tat va dang nhap duoc. */
    @Nullable
    public AuthSession getSession() {
        return session;
    }

    /** True khi co the luu token va vao thang man hinh chinh. */
    public boolean hasSession() {
        return session != null && !session.isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        return "GoogleLoginResult{onboardingRequired=" + onboardingRequired
                + ", nextStep='" + getNextStep() + '\''
                + ", hasLinkToken=" + (linkToken != null)
                + ", hasSession=" + hasSession()
                + '}';
    }
}
