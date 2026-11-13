package com.doan.studyy.features.auth.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Cau thong bao theo ma status cua Google Sign-In cu.
 *
 * <h3>Vi sao phai khoa lai</h3>
 * <p>Tren may vivo, duong Credential Manager bi provider cua OEM lam chet
 * (xem {@link GoogleSignInClient}), nen nut Google roi xuong
 * {@link LegacyGoogleSignIn}. Duong nay tra loi qua ma status cua
 * {@code ApiException}, va cau chu hien cho nguoi dung phu thuoc hoan toan vao
 * viec map so sang nghia.
 *
 * <p>Hai ma quan trong nhat:
 * <ul>
 *   <li>{@code 12501} — nguoi dung dong bang chon. **Khong phai loi**, khong
 *       duoc hien thong bao do.</li>
 *   <li>{@code 10} — {@code DEVELOPER_ERROR}: cau hinh OAuth thieu SHA-1.
 *       Thong bao phai noi viec phai lam, khong chi "da xay ra loi".</li>
 * </ul>
 *
 * <p>Test thuan JVM: khong cham vao GMS, chi kiem tra phan map chuoi.
 */
public class LegacyGoogleSignInTest {

    @Test
    public void cancelled_status_12501_noi_ro_la_nguoi_dung_huy() {
        String message = LegacyGoogleSignIn.describeStatus(
                LegacyGoogleSignIn.STATUS_CANCELLED);

        assertTrue(message.toLowerCase().contains("huỷ")
                || message.toLowerCase().contains("hủy"));
        // Khong duoc goi day la "that bai" — nguoi dung chu dong dong.
        assertFalse(message.toLowerCase().contains("thất bại"));
    }

    @Test
    public void developer_error_chi_ra_viec_phai_lam() {
        String message = LegacyGoogleSignIn.describeStatus(
                LegacyGoogleSignIn.STATUS_DEVELOPER_ERROR);

        // Nguoi cau hinh doc duoc ngay: thieu dang ky package + SHA-1.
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
        // null/khac ApiException: khong co ma status, khong duoc nem.
        assertEquals(0, LegacyGoogleSignIn.statusOf(
                new IllegalStateException("intent hong")));
    }

    @Test
    public void chi_bo_qua_khi_nguoi_dung_huy() {
        // Huy: khong co gi de sua, dung hien loi.
        assertFalse(LegacyGoogleSignIn.isRecoverableByOtherProvider(
                LegacyGoogleSignIn.STATUS_CANCELLED));

        // Cac ma con lai deu la van de moi truong/cau hinh.
        assertTrue(LegacyGoogleSignIn.isRecoverableByOtherProvider(
                LegacyGoogleSignIn.STATUS_DEVELOPER_ERROR));
        assertTrue(LegacyGoogleSignIn.isRecoverableByOtherProvider(
                LegacyGoogleSignIn.STATUS_SERVICE_MISSING));
    }
}
