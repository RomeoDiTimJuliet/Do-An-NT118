package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Yêu cầu tạo / dùng mã khóa do server cấp
 * ({@code POST /auth/passkeys/login/options} va {@code /register/options}).
 *
 * <p>{@link #getOptions()} là chuỗi JSON đưa thẳng cho Credential Manager.
 * {@link #getRequestId()} phải gửi lại nguyên vẹn ở bước finish; server chỉ
 * chấp nhận một lần và hết hạn sau vài phút.
 */
public final class PasskeyOptions {

    @SerializedName("requestId")
    @Nullable
    private String requestId;

    @SerializedName("options")
    @Nullable
    private String options;

    /** Gson cần constructor rỗng. */
    public PasskeyOptions() {
    }

    public PasskeyOptions(@Nullable String requestId, @Nullable String options) {
        this.requestId = requestId;
        this.options = options;
    }

    @NonNull
    public String getRequestId() {
        return requestId == null ? "" : requestId;
    }

    @NonNull
    public String getOptions() {
        return options == null ? "" : options;
    }

    /** True khi đủ hai trường để gọi Credential Manager. */
    public boolean isUsable() {
        return !getRequestId().isEmpty() && !getOptions().isEmpty();
    }

    @NonNull
    @Override
    public String toString() {
        // Không in challenge ra log.
        return "PasskeyOptions{requestId=" + (getRequestId().isEmpty() ? "<empty>" : "<hidden>") + '}';
    }
}
