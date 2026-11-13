package com.doan.studyy.features.auth.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.utils.ValidationUtils;

/**
 * Chon cau thong bao hien cho nguoi dung khi dang nhap that bai.
 *
 * <p>Tach ra khoi {@code LoginFragment} vi day la cho de sai mot cach am tham:
 * cau chu hien ra van "dung ngu phap" nhung noi ve mot thu nguoi dung khong
 * dang nhap. Khong co Android o day nen test chay duoc bang JUnit thuong.
 */
public final class LoginErrorText {

    /**
     * Backend chan dang nhap khi {@code phone_verified = false}, va tra cung
     * mot cau {@code "Số điện thoại chưa được xác minh"} du nguoi dung dang
     * nhap bang **email** — vi rang buoc nam o tai khoan chu khong o dinh danh
     * dang nhap. Voi nguoi vua go email, cau do khong chi ra duoc viec can lam.
     */
    static final String PHONE_NOT_VERIFIED_BY_EMAIL =
            "Tài khoản này chưa xác minh số điện thoại. "
                    + "Hãy đăng nhập bằng số điện thoại để hoàn tất xác minh.";

    private static final String FALLBACK = "Đăng nhập không thành công. Vui lòng thử lại.";

    private LoginErrorText() {
    }

    /**
     * Cau hien duoi o mat khau.
     *
     * @param kind       nhom loi tu {@link ApiException}; {@code null} khi loi
     *                   khong den tu tang network
     * @param identifier dinh danh nguoi dung vua go (email hoac so dien thoai)
     * @param message    cau cua backend, co the {@code null} hoac rong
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

        // 403 khi dang nhap bang *so dien thoai* da duoc xu ly rieng: man dang
        // nhap chuyen sang man xac minh, nen toi day chi con truong hop email.
        String trimmed = identifier == null ? "" : identifier.trim();

        if (ValidationUtils.isValidEmail(trimmed)) {
            return PHONE_NOT_VERIFIED_BY_EMAIL;
        }

        return fallback;
    }
}
