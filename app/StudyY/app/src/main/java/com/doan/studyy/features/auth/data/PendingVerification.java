package com.doan.studyy.features.auth.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Du lieu ngan han cua buoc "xac minh so dien thoai" ngay sau khi dang ky.
 *
 * <h3>Vi sao khong truyen qua {@code Bundle} arguments</h3>
 * <p>Man hinh xac minh can mat khau de xin lai secret khi nguoi dung lam mat QR
 * ({@code POST /auth/totp/setup}). Neu nhet mat khau vao arguments thi
 * {@code FragmentManager} se ghi no xuong dia trong saved state khi tien trinh
 * bi huy — mat khau nam trong file khong ma hoa. Giu trong bo nho thi mat khi
 * tien trinh chet, va man hinh xac minh khi do quay ve man dang nhap kem thong
 * bao, dung nhu mong doi.
 *
 * <p>Khong phai cach luu tru: du lieu bi xoa ngay khi xac minh xong hoac khi
 * nguoi dung roi luong nay.
 */
public final class PendingVerification {

    @Nullable
    private static Entry current;

    private PendingVerification() {
    }

    /** Mot lan dang ky vua xong, chua xac minh so dien thoai. */
    public static final class Entry {

        @NonNull
        private final String phoneNumber;

        @NonNull
        private final String password;

        @Nullable
        private final String secret;

        @Nullable
        private final String otpauthUri;

        public Entry(
                @NonNull String phoneNumber,
                @NonNull String password,
                @Nullable String secret,
                @Nullable String otpauthUri
        ) {
            this.phoneNumber = phoneNumber;
            this.password = password;
            this.secret = secret;
            this.otpauthUri = otpauthUri;
        }

        @NonNull
        public String getPhoneNumber() {
            return phoneNumber;
        }

        @NonNull
        public String getPassword() {
            return password;
        }

        @Nullable
        public String getSecret() {
            return secret;
        }

        @Nullable
        public String getOtpauthUri() {
            return otpauthUri;
        }

        /** Thay secret sau khi xin lai tu {@code /auth/totp/setup}. */
        @NonNull
        public Entry withSecret(@Nullable String newSecret, @Nullable String newUri) {
            return new Entry(phoneNumber, password, newSecret, newUri);
        }
    }

    public static void put(@NonNull Entry entry) {
        current = entry;
    }

    @Nullable
    public static Entry get() {
        return current;
    }

    /** Xoa khi da xac minh xong hoac khi luong bi bo. */
    public static void clear() {
        current = null;
    }
}
