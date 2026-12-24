package com.doan.studyy.core.network.body;

import androidx.annotation.NonNull;

import com.google.gson.annotations.SerializedName;

/**
 * Body của {@code PUT /users/me}.
 *
 * <p>Backend chỉ cho sửa họ và tên: số điện thoại, email và mật khẩu là định
 * danh đăng nhập nên phải đi qua luồng xác minh riêng (chưa có), và mật khẩu có
 * endpoint {@code /auth/password/change}.
 *
 * <p>Hai trường đều là {@code @NonNull} và có thể là chuỗi rỗng: tài khoản tạo
 * bằng Google có thể chưa có tên, và backend coi chuỗi rỗng là hợp lệ để họ vẫn
 * sửa được tên sau này.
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
