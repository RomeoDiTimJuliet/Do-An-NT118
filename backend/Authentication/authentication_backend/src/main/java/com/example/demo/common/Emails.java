package com.example.demo.common;

import java.util.Locale;

/**
 * Chuan hoa va kiem tra dinh dang email.
 *
 * <p>Email luu trong CSDL luon o dang chu thuong, khong khoang trang dau/cuoi.
 * Nho vay so sanh trung khop khong phu thuoc vao cach nguoi dung go.
 */
public final class Emails {

    /**
     * Dinh dang toi gian nhung du chat: phan truoc @ khong rong, phan sau @
     * co it nhat mot dau cham va khong chua khoang trang.
     */
    private static final String REGEX =
            "^[A-Za-z0-9.+_%'-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$";

    private static final int MAX_LENGTH = 255;

    private Emails() {
    }

    /** Tra ve email da chuan hoa, hoac null neu dau vao rong. */
    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }

        String trimmed = raw.trim();

        if (trimmed.isEmpty()) {
            return null;
        }

        return trimmed.toLowerCase(Locale.ROOT);
    }

    /** True neu gia tri da chuan hoa co dang mot email hop le. */
    public static boolean isValid(String normalized) {
        return normalized != null
                && normalized.length() <= MAX_LENGTH
                && normalized.matches(REGEX);
    }

    /** True neu dinh danh nguoi dung nhap duoc hieu la email. */
    public static boolean looksLikeEmail(String identifier) {
        return identifier != null && identifier.indexOf('@') >= 0;
    }
}
