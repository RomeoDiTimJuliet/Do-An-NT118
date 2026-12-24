package com.doan.studyy.core.utils;

/**
 * Kiểm tra định dạng dữ liệu người dùng nhập.
 *
 * <p>Các hàm ở đây phải khớp với ràng buộc của backend, nếu không người dùng
 * sẽ bị chặn ở client trong khi server chấp nhận (hoặc ngược lại):
 * <ul>
 *   <li>Số điện thoại: {@code StudySessionService} và {@code RegisterRequest}
 *       dùng {@code ^0[35789]\d{8}$} — 10 số, đầu 03/05/07/08/09.</li>
 *   <li>Email: {@code RegisterRequest} dùng {@code @Email} của Jakarta, tức là
 *       chấp nhận mọi tên miền chứ không chỉ {@code gmail.com}.</li>
 * </ul>
 */
public final class ValidationUtils {

    /**
     * Regex email dùng chung.
     *
     * <p>Không phải RFC 5322 đầy đủ (không ai viết đúng), nhưng chặt hơn
     * {@code @Email} của Jakarta ở chỗ nó **bắt buộc** có dấu chấm trong tên
     * miền: người dùng gõ {@code an@gmail} mà không thấy lỗi thì sẽ cho là
     * server lỗi.
     */
    private static final String EMAIL_REGEX =
            "(?i)^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$";

    private ValidationUtils() {
    }

    /** True khi chuỗi chỉ gồm chữ số 0-9. */
    public static boolean isAllDigits(String input) {
        return input != null && input.matches("^\\d+$");
    }

    /** Số điện thoại di động Việt Nam: 10 số, đầu 03/05/07/08/09. */
    public static boolean isValidVietnamesePhoneNumber(String phone) {
        return phone != null && phone.matches("^0[35789]\\d{8}$");
    }

    /** Email hợp lệ với bất kỳ tên miền nào (không chỉ gmail). */
    public static boolean isValidEmail(String email) {
        return email != null && email.matches(EMAIL_REGEX);
    }

    /**
     * Giữ lại tên cũ cho code chưa đổi; hành vi đã được nới rộng thành "email
     * hợp lệ" thay vì chỉ {@code @gmail.com}.
     *
     * @deprecated dùng {@link #isValidEmail(String)}
     */
    @Deprecated
    public static boolean isValidGmail(String email) {
        return isValidEmail(email);
    }

    /**
     * Định danh đăng nhập: số điện thoại nếu toàn chữ số, ngược lại là email.
     *
     * <p>Backend phân giải theo đúng quy tắc này (xem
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

    /** True khi hai mật khẩu giống nhau và không rỗng. */
    public static boolean isPasswordMatching(String password, String confirmPassword) {
        return password != null && password.equals(confirmPassword);
    }
}
