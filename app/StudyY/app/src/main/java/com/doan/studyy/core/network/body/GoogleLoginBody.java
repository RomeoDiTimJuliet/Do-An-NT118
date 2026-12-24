package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body của {@code POST /auth/oauth/google}. */
public final class GoogleLoginBody {

    @SerializedName("idToken")
    @NonNull
    private final String idToken;

    public GoogleLoginBody(@NonNull String idToken) {
        this.idToken = idToken;
    }
}
