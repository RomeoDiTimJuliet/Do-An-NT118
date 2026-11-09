package com.doan.studyy.core.utils;

/**
 * Kiem tra dinh dang du lieu nguoi dung nhap.
 *
 * <p>Cac ham o day phai khop voi rang buoc cua backend, neu khong nguoi dung
 * se bi chan o client trong khi server chap nhan (hoac nguoc lai):
 * <ul>
 *   <li>So dien thoai: {@code StudySessionService} va {@code RegisterRequest}
 *       dung {@code ^0[35789]\d{8}$} — 10 so, dau 03/05/07/08/09.</li>
 *   <li>Email: {@code RegisterRequest} dung {@code @Email} cua Jakarta, tuc la
 *       chap nhan moi ten mien chu khong chi {@code gmail.com}.</li>
 * </ul>
 */
public final class ValidationUtils {

    /**
     * Regex email dung chung.
     *
     * <p>Khong phai RFC 5322 day du (khong ai viet dung), nhung chat hon
     * {@code @Email} cua Jakarta o cho no **bat buoc** co dau cham trong ten
     * mien: nguoi dung go {@code an@gmail} ma khong thay loi thi se cho la
     * server loi.
     */
    private static final String EMAIL_REGEX =
            "(?i)^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$";

    private ValidationUtils() {
    }

    /** True khi chuoi chi gom chu so 0-9. */
    public static boolean isAllDigits(String input) {
        return input != null && input.matches("^\\d+$");
    }

    /** So dien thoai di dong Viet Nam: 10 so, dau 03/05/07/08/09. */
    public static boolean isValidVietnamesePhoneNumber(String phone) {
        return phone != null && phone.matches("^0[35789]\\d{8}$");
    }

    /** Email hop le voi bat ky ten mien nao (khong chi gmail). */
    public static boolean isValidEmail(String email) {
        return email != null && email.matches(EMAIL_REGEX);
    }

    /**
     * Giu lai ten cu cho code chua doi; hanh vi da duoc noi rong thanh "email
     * hop le" thay vi chi {@code @gmail.com}.
     *
     * @deprecated dung {@link #isValidEmail(String)}
     */
    @Deprecated
    public static boolean isValidGmail(String email) {
        return isValidEmail(email);
    }

    /**
     * Dinh danh dang nhap: so dien thoai neu toan chu so, nguoc lai la email.
     *
     * <p>Backend phan giai theo dung quy tac nay (xem
     * {@code AuthService.validateLoginCredentials}).
     */
    public static boolean isValidUsernameOrContact(String input) {
        if (input == null || input.trim().isEmpty()) {
            return false;
        }
        String trimmed = input.trim();
        return isAllDigits(trimmed)
                ? isValidVietnamesePhoneNumber(trimmed)
                : isValidEmail(trimmed);
    }

    /** True khi hai mat khau giong nhau va khong rong. */
    public static boolean isPasswordMatching(String password, String confirmPassword) {
        return password != null && password.equals(confirmPassword);
    }
}
