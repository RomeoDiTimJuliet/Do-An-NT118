package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body của {@code POST /auth/passkeys/login/finish} và
 * {@code /auth/passkeys/register/finish}.
 *
 * <p>{@code credential} là chuỗi JSON Credential Manager trả về (gửi nguyên,
 * không parse). {@code name} chỉ dùng khi đăng ký; null thì Gson bỏ qua trường.
 */
public final class PasskeyFinishBody {

    @SerializedName("requestId")
    @NonNull
    private final String requestId;

    @SerializedName("credential")
    @NonNull
    private final String credential;

    @SerializedName("name")
    @Nullable
    private final String name;

    public PasskeyFinishBody(
            @NonNull String requestId,
            @NonNull String credential,
            @Nullable String name
    ) {
        this.requestId = requestId;
        this.credential = credential;
        this.name = name;
    }
}
