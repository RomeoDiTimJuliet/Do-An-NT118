package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body của {@code POST /users/me/google}: Google ID token của tài khoản cần liên kết. */
public final class LinkGoogleBody {

    @SerializedName("idToken")
    @NonNull
    private final String idToken;

    public LinkGoogleBody(@NonNull String idToken) {
        this.idToken = idToken;
    }
}
