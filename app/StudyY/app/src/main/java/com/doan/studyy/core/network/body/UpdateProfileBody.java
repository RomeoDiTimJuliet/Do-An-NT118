package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/**
 * Body cua {@code PUT /users/me}.
 *
 * <p>Backend chi cho sua ho va ten: so dien thoai, email va mat khau la dinh
 * danh dang nhap nen phai di qua luong xac minh rieng (chua co), va mat khau co
 * endpoint {@code /auth/password/change}.
 *
 * <p>Hai truong deu la {@code @NonNull va co the la chuoi rong}: tai khoan tao
 * bang Google co the chua co ten, va backend coi chuoi rong la hop le de ho van
 * sua duoc ten sau nay.
 */
public final class UpdateProfileBody {

    @SerializedName("lastName")
    @NonNull
    private final String lastName;

    @SerializedName("firstName")
    @NonNull
    private final String firstName;

    public UpdateProfileBody(@NonNull String lastName, @NonNull String firstName) {
        this.lastName = lastName == null ? "" : lastName;
        this.firstName = firstName == null ? "" : firstName;
    }
}
