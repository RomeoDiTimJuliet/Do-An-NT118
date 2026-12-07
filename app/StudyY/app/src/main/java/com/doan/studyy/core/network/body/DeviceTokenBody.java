package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/** Body của {@code POST /groups/devices}: token FCM của máy này. */
public final class DeviceTokenBody {

    @SerializedName("token")
    @NonNull
    private final String token;

    public DeviceTokenBody(@NonNull String token) {
        this.token = token;
    }
}
