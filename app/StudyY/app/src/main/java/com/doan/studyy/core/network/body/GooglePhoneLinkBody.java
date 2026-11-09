package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code POST /auth/oauth/google/phone} va
 * {@code /phone/resume}.
 *
 * <p>{@code lastName}/{@code firstName} bo trong duoc (nguoi dung co the chua
 * dien ten); Gson bo han truong null khoi JSON.
 */
public final class GooglePhoneLinkBody {

    @SerializedName("linkToken")
    @NonNull
    private final String linkToken;

    @SerializedName("phoneNumber")
    @Nullable
    private final String phoneNumber;

    @SerializedName("lastName")
    @Nullable
    private final String lastName;

    @SerializedName("firstName")
    @Nullable
    private final String firstName;

    private GooglePhoneLinkBody(
            @NonNull String linkToken,
            @Nullable String phoneNumber,
            @Nullable String lastName,
            @Nullable String firstName
    ) {
        this.linkToken = linkToken;
        this.phoneNumber = phoneNumber;
        this.lastName = emptyToNull(lastName);
        this.firstName = emptyToNull(firstName);
    }

    /** Gan so dien thoai va (tuy chon) ten hien thi. */
    @NonNull
    public static GooglePhoneLinkBody link(
            @NonNull String linkToken,
            @NonNull String phoneNumber,
            @Nullable String lastName,
            @Nullable String firstName
    ) {
        return new GooglePhoneLinkBody(linkToken, phoneNumber, lastName, firstName);
    }

    /** Lay lai QR khi nguoi dung thoat giua luc quet ma. */
    @NonNull
    public static GooglePhoneLinkBody resume(@NonNull String linkToken) {
        return new GooglePhoneLinkBody(linkToken, null, null, null);
    }

    @Nullable
    private static String emptyToNull(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
