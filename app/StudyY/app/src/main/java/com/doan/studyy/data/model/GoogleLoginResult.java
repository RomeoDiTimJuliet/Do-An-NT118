package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Kết quả bước 1 của đăng nhập Google ({@code POST /auth/oauth/google}).
 *
 * <p>Có đúng hai khả năng, không bao giờ cả hai cùng lúc:
 * <ul>
 *   <li>Tài khoản đã hoàn tất: {@link #isOnboardingRequired()} = false,
 *       {@link #getSession()} khác null — đăng nhập được ngay.</li>
 *   <li>Tài khoản chưa hoàn tất: {@code onboardingRequired} = true,
 *       {@link #getLinkToken()} khác null, {@code session} = null —
 *       phải đi tiếp theo {@link #getNextStep()}.</li>
 * </ul>
 */
public final class GoogleLoginResult {

    /** Bước tiếp theo cho tài khoản Google chưa hoàn tất. */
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

    /** Gson cần constructor rỗng. */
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

    /** Phiên liên kết sống 15 phút; null khi tài khoản đã hoàn tất. */
    @Nullable
    public String getLinkToken() {
        return linkToken;
    }

    public long getLinkTokenExpiresInSeconds() {
        return linkTokenExpiresInSeconds;
    }

    /** Thông tin hiển thị ở màn hình liên kết số điện thoại. */
    @Nullable
    public GoogleAccount getAccount() {
        return account;
    }

    /** Chỉ khác null khi tài khoản đã hoàn tất và đăng nhập được. */
    @Nullable
    public AuthSession getSession() {
        return session;
    }

    /** True khi có thể lưu token và vào thẳng màn hình chính. */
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
