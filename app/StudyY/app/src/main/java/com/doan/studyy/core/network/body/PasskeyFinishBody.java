package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code POST /auth/passkeys/login/finish} va
 * {@code /auth/passkeys/register/finish}.
 *
 * <p>{@code credential} la chuoi JSON Credential Manager tra ve (gui nguyen,
 * khong parse). {@code name} chi dung khi dang ky; null thi Gson bo qua truong.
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
