package com.doan.studyy.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.Locale;
import java.util.Objects;

/**
 * Ho so nguoi dung, dung chung cho Auth, Home, Chat va Room.
 *
 * <p>Khop voi {@code GET /auth/me} cua backend:
 * <pre>
 * { "id":12, "phoneNumber":"0901234567", "email":"an@example.com",
 *   "firstName":"An", "lastName":"Nguyễn",
 *   "phoneVerified":true, "totpEnabled":true, "hasPassword":true }
 * </pre>
 *
 * <p>Hai truong co the null that su:
 * <ul>
 *   <li>{@code phoneNumber} — tai khoan Google vua tao, chua lien ket so.</li>
 *   <li>{@code email} — tai khoan cu (truoc v0.6) dang ky chi bang so dien
 *       thoai, khong co email.</li>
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

    /** Moc phien ban anh tai len (epoch millis); null khi chua co anh. */
    @SerializedName("avatarVersion")
    @Nullable
    private Long avatarVersion;

    @SerializedName("phoneVerified")
    private boolean phoneVerified;

    @SerializedName("totpEnabled")
    private boolean totpEnabled;

    /** Mac dinh true: backend cu khong gui truong nay. */
    @SerializedName("hasPassword")
    private boolean hasPassword = true;

    /** True khi tai khoan da lien ket Google; da lien ket thi khong doi duoc. */
    @SerializedName("googleLinked")
    private boolean googleLinked;

    /** Gson can constructor rong. */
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

    /** URL anh dai dien; chi co voi tai khoan dang nhap bang Google. */
    @Nullable
    public String getAvatarUrl() {
        return avatarUrl;
    }

    /** Phien ban anh tai len, 0 khi chua co (khi do hien chu cai dau). */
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
     * False voi tai khoan tao bang Google chua dat mat khau. UI dung co nay
     * de hien "Dat mat khau" thay vi "Doi mat khau".
     */
    public boolean hasPassword() {
        return hasPassword;
    }

    public boolean isGoogleLinked() {
        return googleLinked;
    }

    /** "Nguyễn An" — ten day du de hien thi. */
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
            // Tai khoan Google co the chua co ten; dung email hoac so lam ban:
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
     * Chu viet tat de ve avatar khi chua co anh: "ĐN" cho "Đoàn Đăng Nguyên".
     * Lay chu dau cua tu cuoi va tu dau.
     */
    @NonNull
    public String getInitials() {
        String first = firstInitialOf(firstName);
        String last = firstInitialOf(lastName);
        String initials = last + first;
        if (initials.isEmpty()) {
            String source = email != null ? email : (phoneNumber != null ? phoneNumber : "");
            String fallback = firstInitialOf(source);
            // Locale.ROOT: chu viet tat phai giong nhau tren moi may, khong phu
            // thuoc ngon ngu he thong (vi du thu toc doi 'i' thanh 'İ').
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
