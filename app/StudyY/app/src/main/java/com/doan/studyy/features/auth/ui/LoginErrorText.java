package com.doan.studyy.features.auth.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.utils.ValidationUtils;

/**
 * Chọn câu thông báo hiện cho người dùng khi đăng nhập thất bại.
 *
 * <p>Tách ra khỏi {@code LoginFragment} vì đây là chỗ dễ sai một cách âm thầm:
 * câu chữ hiện ra vẫn "đúng ngữ pháp" nhưng nói về một thứ người dùng không
 * đăng nhập. Không có Android ở đây nên test chạy được bằng JUnit thường.
 */
public final class LoginErrorText {

    /**
     * Backend chặn đăng nhập khi {@code phone_verified = false}, và trả cùng
     * một câu {@code "Số điện thoại chưa được xác minh"} dù người dùng đang
     * nhập bằng <strong>email</strong> — vì ràng buộc nằm ở tài khoản chứ không ở định danh
     * đăng nhập. Với người vừa gõ email, câu đó không chỉ ra được việc cần làm.
     */
    static final String PHONE_NOT_VERIFIED_BY_EMAIL =
            "Tài khoản này chưa xác minh số điện thoại. "
                    + "Hãy đăng nhập bằng số điện thoại để hoàn tất xác minh.";

    private static final String FALLBACK = "Đăng nhập không thành công. Vui lòng thử lại.";

    private LoginErrorText() {
    }

    /**
     * Câu hiện dưới ô mật khẩu.
     *
     * @param kind       nhóm lỗi từ {@link ApiException}; {@code null} khi lỗi
     *                   không đến từ tầng network
     * @param identifier định danh người dùng vừa gõ (email hoặc số điện thoại)
     * @param message    câu của backend, có thể {@code null} hoặc rỗng
     */
    @NonNull
    public static String describe(@Nullable ApiException.Kind kind,
                                  @Nullable String identifier,
                                  @Nullable String message) {

        String fallback = (message == null || message.trim().isEmpty())
                ? FALLBACK
                : message;

        if (kind != ApiException.Kind.FORBIDDEN) {
            return fallback;
        }

        // 403 khi đăng nhập bằng *số điện thoại* đã được xử lý riêng: màn đăng
        // nhập chuyển sang màn xác minh, nên tới đây chỉ còn trường hợp email.
        String trimmed = identifier == null ? "" : identifier.trim();

        if (ValidationUtils.isValidEmail(trimmed)) {
            return PHONE_NOT_VERIFIED_BY_EMAIL;
        }

        return fallback;
    }
}
