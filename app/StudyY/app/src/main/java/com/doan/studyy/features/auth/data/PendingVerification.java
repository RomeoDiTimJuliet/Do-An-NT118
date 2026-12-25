package com.doan.studyy.features.auth.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Dữ liệu ngắn hạn của bước "xác minh số điện thoại" ngay sau khi đăng ký.
 *
 * <h2>Vì sao không truyền qua {@code Bundle} arguments</h2>
 * <p>Màn hình xác minh cần mật khẩu để xin lại secret khi người dùng làm mất QR
 * ({@code POST /auth/totp/setup}). Nếu nhét mật khẩu vào arguments thì
 * {@code FragmentManager} sẽ ghi nó xuống đĩa trong saved state khi tiến trình
 * bị hủy — mật khẩu nằm trong file không mã hóa. Giữ trong bộ nhớ thì mất khi
 * tiến trình chết, và màn hình xác minh khi đó quay về màn đăng nhập kèm thông
 * báo, đúng như mong đợi.
 *
 * <p>Không phải cách lưu trữ: dữ liệu bị xóa ngay khi xác minh xong hoặc khi
 * người dùng rời luồng này.
 */
public final class PendingVerification {

    @Nullable
    private static Entry current;

    private PendingVerification() {
    }

    /** Một lần đăng ký vừa xong, chưa xác minh số điện thoại. */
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

        /** Thay secret sau khi xin lại từ {@code /auth/totp/setup}. */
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

    /** Xóa khi đã xác minh xong hoặc khi luồng bị bỏ. */
    public static void clear() {
        current = null;
    }
}
