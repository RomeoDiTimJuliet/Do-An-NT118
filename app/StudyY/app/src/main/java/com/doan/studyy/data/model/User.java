package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Locale;
import java.util.Objects;

/**
 * Hồ sơ người dùng, dùng chung cho Auth, Home, Chat và Room.
 *
 * <p>Khớp với {@code GET /auth/me} của backend:
 * <pre>
 * { "id":12, "phoneNumber":"0901234567", "email":"an@example.com",
 *   "firstName":"An", "lastName":"Nguyễn",
 *   "phoneVerified":true, "totpEnabled":true, "hasPassword":true }
 * </pre>
 *
 * <p>Hai trường có thể null thật sự:
 * <ul>
 *   <li>{@code phoneNumber} — tài khoản Google vừa tạo, chưa liên kết số.</li>
 *   <li>{@code email} — tài khoản cũ (trước v0.6) đăng ký chỉ bằng số điện
 *       thoại, không có email.</li>
 * </ul>
 */
public final class User {

    @SerializedName("id")
    private long id;

    @SerializedName("phoneNumber")
    @Nullable
    private String phoneNumber;

    @SerializedName("email")
    @Nullable
    private String email;

    @SerializedName("firstName")
    @Nullable
    private String firstName;

    @SerializedName("lastName")
    @Nullable
    private String lastName;

    @SerializedName("avatarUrl")
    @Nullable
    private String avatarUrl;

    /** Mốc phiên bản ảnh tải lên (epoch millis); null khi chưa có ảnh. */
    @SerializedName("avatarVersion")
    @Nullable
    private Long avatarVersion;

    @SerializedName("phoneVerified")
    private boolean phoneVerified;

    @SerializedName("totpEnabled")
    private boolean totpEnabled;

    /** Mặc định true: backend cũ không gửi trường này. */
    @SerializedName("hasPassword")
    private boolean hasPassword = true;

    /** True khi tài khoản đã liên kết Google; đã liên kết thì không đổi được. */
    @SerializedName("googleLinked")
    private boolean googleLinked;

    /** Gson cần constructor rỗng. */
    public User() {
    }

    public User(
            long id,
            @Nullable String phoneNumber,
            @Nullable String email,
            @Nullable String firstName,
            @Nullable String lastName,
            @Nullable String avatarUrl,
            boolean phoneVerified,
            boolean totpEnabled,
            boolean hasPassword
    ) {
        this.id = id;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.avatarUrl = avatarUrl;
        this.phoneVerified = phoneVerified;
        this.totpEnabled = totpEnabled;
        this.hasPassword = hasPassword;
    }

    public long getId() {
        return id;
    }

    @Nullable
    public String getPhoneNumber() {
        return phoneNumber;
    }

    @Nullable
    public String getEmail() {
        return email;
    }

    @Nullable
    public String getFirstName() {
        return firstName;
    }

    @Nullable
    public String getLastName() {
        return lastName;
    }

    /** URL ảnh đại diện; chỉ có với tài khoản đăng nhập bằng Google. */
    @Nullable
    public String getAvatarUrl() {
        return avatarUrl;
    }

    /** Phiên bản ảnh tải lên, 0 khi chưa có (khi đó hiện chữ cái đầu). */
    public long getAvatarVersion() {
        return avatarVersion == null ? 0L : avatarVersion;
    }

    public boolean isPhoneVerified() {
        return phoneVerified;
    }

    public boolean isTotpEnabled() {
        return totpEnabled;
    }

    /**
     * False với tài khoản tạo bằng Google chưa đặt mật khẩu. UI dùng cờ này
     * để hiện "Đặt mật khẩu" thay vì "Đổi mật khẩu".
     */
    public boolean hasPassword() {
        return hasPassword;
    }

    public boolean isGoogleLinked() {
        return googleLinked;
    }

    /** "Nguyễn An" — tên đầy đủ để hiển thị. */
    @NonNull
    public String getDisplayName() {
        StringBuilder builder = new StringBuilder();
        if (lastName != null && !lastName.trim().isEmpty()) {
            builder.append(lastName.trim());
        }
        if (firstName != null && !firstName.trim().isEmpty()) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(firstName.trim());
        }
        if (builder.length() == 0) {
            // Tài khoản Google có thể chưa có tên; dùng email hoặc số làm ban:
            if (email != null && !email.isEmpty()) {
                return email;
            }
            if (phoneNumber != null && !phoneNumber.isEmpty()) {
                return phoneNumber;
            }
            return "Người dùng StudyY";
        }
        return builder.toString();
    }

    /**
     * Chữ viết tắt để vẽ avatar khi chưa có ảnh: "ĐN" cho "Đoàn Đăng Nguyên".
     * Lấy chữ đầu của từ cuối và từ đầu.
     */
    @NonNull
    public String getInitials() {
        String first = firstInitialOf(firstName);
        String last = firstInitialOf(lastName);
        String initials = last + first;
        if (initials.isEmpty()) {
            String source = email != null ? email : (phoneNumber != null ? phoneNumber : "");
            String fallback = firstInitialOf(source);
            // Locale.ROOT: chữ viết tắt phải giống nhau trên mọi máy, không phụ
            // thuộc ngôn ngữ hệ thống (ví dụ thu toc đổi 'i' thành 'İ').
            return fallback.isEmpty() ? "?" : fallback.toUpperCase(Locale.ROOT);
        }
        return initials.toUpperCase(Locale.ROOT);
    }

    @NonNull
    private static String firstInitialOf(@Nullable String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        return String.valueOf(trimmed.charAt(0));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User)) {
            return false;
        }
        User other = (User) o;
        return id == other.id
                && phoneVerified == other.phoneVerified
                && totpEnabled == other.totpEnabled
                && hasPassword == other.hasPassword
                && googleLinked == other.googleLinked
                && Objects.equals(phoneNumber, other.phoneNumber)
                && Objects.equals(email, other.email)
                && Objects.equals(firstName, other.firstName)
                && Objects.equals(lastName, other.lastName)
                && Objects.equals(avatarUrl, other.avatarUrl);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, phoneNumber, email, firstName, lastName, avatarUrl,
                phoneVerified, totpEnabled, hasPassword, googleLinked);
    }

    @NonNull
    @Override
    public String toString() {
        return "User{id=" + id
                + ", phoneNumber='" + phoneNumber + '\''
                + ", email='" + email + '\''
                + ", phoneVerified=" + phoneVerified
                + ", totpEnabled=" + totpEnabled
                + ", hasPassword=" + hasPassword
                + '}';
    }
}
