package com.doan.studyy.features.auth.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.network.ApiException;

import org.junit.Test;

/**
 * Câu thông báo lỗi trên màn đăng nhập.
 *
 * <h2>Lỗi đã xảy ra</h2>
 * <p>Người dùng gõ email của một tài khoản chưa xác minh số điện thoại, app
 * hiện nguyên văn câu của backend:
 * <pre>
 *   Số điện thoại chưa được xác minh
 * </pre>
 * <p>Họ đăng nhập bằng email, không nhập số điện thoại nào, nên câu đó không
 * chỉ ra được việc phải làm. Ngoài ra lỗi còn bị đặt bằng
 * {@code EditText.setError()}: khi ô không focus, Android chỉ vẽ <strong>icon đỏ</strong>
 * chứ không hiện chữ — trên máy thật chỉ thấy một chấm đỏ, không đọc được lỗi.
 * Hai lỗi này đi cùng nhau nên người dùng không biết mình đang ở đâu.
 */
public class LoginErrorTextTest {

    private static final String BACKEND_403 = "Số điện thoại chưa được xác minh";

    @Test
    public void dangNhapBangEmailChuaXacMinhThiHuongDanDungSoDienThoai() {

        String text = LoginErrorText.describe(
                ApiException.Kind.FORBIDDEN,
                "kt123456@example.com",
                BACKEND_403
        );

        assertEquals(LoginErrorText.PHONE_NOT_VERIFIED_BY_EMAIL, text);

        // Phải nói rõ số điện thoại là đường đi tiếp theo, không chỉ báo lỗi.
        assertTrue("thiếu hướng dẫn đăng nhập bằng số điện thoại: " + text,
                text.contains("số điện thoại"));
        assertTrue("không nêu được việc cần làm: " + text,
                text.contains("xác minh"));
    }

    @Test
    public void dangNhapBangSoDienThoaiGiuNguyenCauBackend() {
        // Trường hợp này không bao giờ tới đây (màn đăng nhập chuyển sang màn
        // xác minh trước), nhưng nếu có thì không được trả về câu dành cho email.
        String text = LoginErrorText.describe(
                ApiException.Kind.FORBIDDEN,
                "0901234567",
                BACKEND_403
        );

        assertEquals(BACKEND_403, text);
    }

    @Test
    public void loiKhacKhongBiDoiCau() {
        String wrongPassword = "Số điện thoại/email hoặc mật khẩu không chính xác";

        assertEquals(wrongPassword, LoginErrorText.describe(
                ApiException.Kind.UNAUTHORIZED, "kt123456@example.com", wrongPassword));

        assertEquals(wrongPassword, LoginErrorText.describe(
                ApiException.Kind.VALIDATION, "kt123456@example.com", wrongPassword));

        assertEquals(wrongPassword, LoginErrorText.describe(
                null, "kt123456@example.com", wrongPassword));

        String noNetwork = "Không có kết nối mạng. Vui lòng kiểm tra Wi-Fi hoặc dữ liệu di động.";

        assertEquals(noNetwork, LoginErrorText.describe(
                ApiException.Kind.NETWORK, "kt123456@example.com", noNetwork));
    }

    @Test
    public void thongBaoRongThiDungCauMacDinh() {
        String fallback = LoginErrorText.describe(
                ApiException.Kind.SERVER, "kt123456@example.com", null);

        assertTrue("câu mặc định không được rỗng", !fallback.trim().isEmpty());

        assertEquals(fallback, LoginErrorText.describe(
                ApiException.Kind.SERVER, "kt123456@example.com", "   "));
    }

    @Test
    public void dinhDanhRongKhongNemLoi() {
        String text = LoginErrorText.describe(ApiException.Kind.FORBIDDEN, null, BACKEND_403);
        assertEquals(BACKEND_403, text);

        text = LoginErrorText.describe(ApiException.Kind.FORBIDDEN, "  ", BACKEND_403);
        assertEquals(BACKEND_403, text);
    }
}
