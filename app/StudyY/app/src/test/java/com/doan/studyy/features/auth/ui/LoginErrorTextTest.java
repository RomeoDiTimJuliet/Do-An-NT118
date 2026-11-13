package com.doan.studyy.features.auth.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.network.ApiException;

import org.junit.Test;

/**
 * Cau thong bao loi tren man dang nhap.
 *
 * <h3>Loi da xay ra</h3>
 * <p>Nguoi dung go email cua mot tai khoan chua xac minh so dien thoai, app
 * hien nguyen van cau cua backend:
 * <pre>
 *   Số điện thoại chưa được xác minh
 * </pre>
 * <p>Ho dang nhap bang email, khong nhap so dien thoai nao, nen cau do khong
 * chi ra duoc viec phai lam. Ngoai ra loi con bi dat bang
 * {@code EditText.setError()}: khi o khong focus, Android chi ve **icon do**
 * chu khong hien chu — tren may that chi thay mot cham do, khong doc duoc loi.
 * Hai loi nay di cung nhau nen nguoi dung khong biet minh dang o dau.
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

        // Phai noi ro so dien thoai la duong di tiep theo, khong chi bao loi.
        assertTrue("thieu huong dan dang nhap bang so dien thoai: " + text,
                text.contains("số điện thoại"));
        assertTrue("khong neu duoc viec can lam: " + text,
                text.contains("xác minh"));
    }

    @Test
    public void dangNhapBangSoDienThoaiGiuNguyenCauBackend() {
        // Truong hop nay khong bao gio toi day (man dang nhap chuyen sang man
        // xac minh truoc), nhung neu co thi khong duoc tra ve cau danh cho email.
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

        assertTrue("cau mac dinh khong duoc rong", !fallback.trim().isEmpty());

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
