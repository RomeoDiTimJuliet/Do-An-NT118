package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/** Quyền vào phòng LiveKit, khớp {@code LiveKitTokenService.Grant}. */
public final class MeetingGrant {

    @SerializedName("url")
    @Nullable
    private String url;

    @SerializedName("token")
    @Nullable
    private String token;

    @SerializedName("room")
    @Nullable
    private String room;

    @SerializedName("identity")
    @Nullable
    private String identity;

    /** Địa chỉ {@code wss://...} để kết nối LiveKit. */
    @NonNull
    public String getUrl() {
        return url == null ? "" : url;
    }

    @NonNull
    public String getToken() {
        return token == null ? "" : token;
    }

    @NonNull
    public String getRoom() {
        return room == null ? "" : room;
    }

    @NonNull
    public String getIdentity() {
        return identity == null ? "" : identity;
    }
}
