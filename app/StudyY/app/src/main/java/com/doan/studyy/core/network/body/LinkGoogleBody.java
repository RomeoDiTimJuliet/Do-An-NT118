package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body cua {@code POST /users/me/google}: Google ID token cua tai khoan can lien ket. */
public final class LinkGoogleBody {

    @SerializedName("idToken")
    @NonNull
    private final String idToken;

    public LinkGoogleBody(@NonNull String idToken) {
        this.idToken = idToken;
    }
}
