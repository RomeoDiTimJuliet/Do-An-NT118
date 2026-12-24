package com.doan.studyy.features.auth.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Câu thông báo theo mã status của Google Sign-In cũ.
 *
 * <h2>Vì sao phải khóa lại</h2>
 * <p>Trên máy vivo, đường Credential Manager bị provider của OEM làm chết
 * (xem {@link GoogleSignInClient}), nên nút Google rơi xuống
 * {@link LegacyGoogleSignIn}. Đường này trả lỗi qua mã status của
 * {@code ApiException}, và câu chữ hiện cho người dùng phụ thuộc hoàn toàn vào
 * việc map số sang nghĩa.
 *
 * <p>Hai mã quan trọng nhất:
 * <ul>
 *   <li>{@code 12501} — người dùng đóng bảng chọn. <strong>Không phải lỗi</strong>, không
 *       được hiện thông báo đỏ.</li>
 *   <li>{@code 10} — {@code DEVELOPER_ERROR}: cấu hình OAuth thiếu SHA-1.
 *       Thông báo phải nói việc phải làm, không chỉ "đã xảy ra lỗi".</li>
 * </ul>
 *
 * <p>Test thuần JVM: không chạm vào GMS, chỉ kiểm tra phần map chuỗi.
 */
public class LegacyGoogleSignInTest {

    @Test
    public void cancelled_status_12501_noi_ro_la_nguoi_dung_huy() {
        String message = LegacyGoogleSignIn.describeStatus(
                LegacyGoogleSignIn.STATUS_CANCELLED);

        assertTrue(message.toLowerCase().contains("huỷ")
                || message.toLowerCase().contains("hủy"));
        // Không được gọi đây là "thất bại" — người dùng chủ động đóng.
        assertFalse(message.toLowerCase().contains("thất bại"));
    }

    @Test
    public void developer_error_chi_ra_viec_phai_lam() {
        String message = LegacyGoogleSignIn.describeStatus(
                LegacyGoogleSignIn.STATUS_DEVELOPER_ERROR);

        // Người cấu hình đọc được ngay: thiếu đăng ký package + SHA-1.
        assertTrue(message.contains("SHA-1"));
        assertTrue(message.contains("Google Cloud Console"));
    }

    @Test
    public void service_missing_goi_y_dung_email_hoac_so_dien_thoai() {
        String message = LegacyGoogleSignIn.describeStatus(
                LegacyGoogleSignIn.STATUS_SERVICE_MISSING);

        assertTrue(message.contains("Google Play Services"));
        assertTrue(message.contains("email"));
    }

    @Test
    public void service_version_cu_yeu_cau_cap_nhat() {
        String message = LegacyGoogleSignIn.describeStatus(
                LegacyGoogleSignIn.STATUS_SERVICE_VERSION_UPDATE_REQUIRED);

        assertTrue(message.toLowerCase().contains("cập nhật"));
    }

    @Test
    public void ma_la_van_hien_ma_de_con_dau_vet() {
        String message = LegacyGoogleSignIn.describeStatus(4242);

        assertTrue(message.contains("4242"));
    }

    @Test
    public void ngoai_le_khong_phai_ApiException_tra_status_0() {
        // null/khác ApiException: không có mã status, không được ném.
        assertEquals(0, LegacyGoogleSignIn.statusOf(
                new IllegalStateException("intent hong")));
    }

    @Test
    public void chi_bo_qua_khi_nguoi_dung_huy() {
        // Hủy: không có gì để sửa, đừng hiện lỗi.
        assertFalse(LegacyGoogleSignIn.isRecoverableByOtherProvider(
                LegacyGoogleSignIn.STATUS_CANCELLED));

        // Các mã còn lại đều là vấn đề môi trường/cấu hình.
        assertTrue(LegacyGoogleSignIn.isRecoverableByOtherProvider(
                LegacyGoogleSignIn.STATUS_DEVELOPER_ERROR));
        assertTrue(LegacyGoogleSignIn.isRecoverableByOtherProvider(
                LegacyGoogleSignIn.STATUS_SERVICE_MISSING));
    }
}
