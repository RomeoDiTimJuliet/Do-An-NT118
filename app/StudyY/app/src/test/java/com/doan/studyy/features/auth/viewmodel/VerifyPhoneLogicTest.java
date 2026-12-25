package com.doan.studyy.features.auth.viewmodel;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.auth.data.PendingVerification;

import org.junit.Test;

/**
 * Logic của màn "Xác minh số điện thoại".
 *
 * <p>Hai hàm này quyết định màn hình có vẽ được QR hay không và có gửi request
 * đi không, nên sai ở đây không ném exception — nó chỉ làm nút bấm "không có
 * tác dụng", thứ khó lần ra nhất.
 */
public class VerifyPhoneLogicTest {

    @Test
    public void maDungSauSoDuocChapNhan() {
        assertTrue(VerifyPhoneViewModel.isValidCode("000000"));
        assertTrue(VerifyPhoneViewModel.isValidCode("123456"));
        assertTrue(VerifyPhoneViewModel.isValidCode("999999"));
    }

    @Test
    public void maSaiDoDaiBiTuChoi() {
        assertFalse(VerifyPhoneViewModel.isValidCode(null));
        assertFalse(VerifyPhoneViewModel.isValidCode(""));
        assertFalse(VerifyPhoneViewModel.isValidCode("12345"));
        assertFalse(VerifyPhoneViewModel.isValidCode("1234567"));
    }

    @Test
    public void maCoKyTuKhacSoBiTuChoi() {
        assertFalse(VerifyPhoneViewModel.isValidCode("12345a"));
        assertFalse(VerifyPhoneViewModel.isValidCode("12 345"));
        assertFalse(VerifyPhoneViewModel.isValidCode("-12345"));
    }

    @Test
    public void coSecretVaUriMoiVeDuocQr() {
        assertTrue(VerifyPhoneViewModel.hasTotp(
                new PendingVerification.Entry("0901234567", "Matkhau123",
                        "JBSWY3DPEHPK3PXP",
                        "otpauth://totp/StudyY:0901234567?secret=JBSWY3DPEHPK3PXP")));
    }

    @Test
    public void thieuSecretHoacUriThiKhongVeQr() {
        // Tài khoản đăng ký từ trước: chỉ có số + mật khẩu, phải xin secret mới.
        assertFalse(VerifyPhoneViewModel.hasTotp(
                new PendingVerification.Entry("0901234567", "Matkhau123", null, null)));

        assertFalse(VerifyPhoneViewModel.hasTotp(
                new PendingVerification.Entry("0901234567", "Matkhau123",
                        "", "otpauth://totp/StudyY:0901234567?secret=X")));

        assertFalse(VerifyPhoneViewModel.hasTotp(
                new PendingVerification.Entry("0901234567", "Matkhau123",
                        "JBSWY3DPEHPK3PXP", "")));

        assertFalse(VerifyPhoneViewModel.hasTotp(null));
    }

    @Test
    public void giuNguyenMatKhauKhiCapLaiSecret() {

        PendingVerification.Entry entry = new PendingVerification.Entry(
                "0901234567", "Matkhau123", "OLD", "otpauth://totp/StudyY:x?secret=OLD");

        PendingVerification.Entry renewed = entry.withSecret(
                "NEW", "otpauth://totp/StudyY:x?secret=NEW");

        // Đổi secret không được làm mất số/mật khẩu — mật khẩu là thứ duy nhất
        // để xin secret tiếp nếu người dùng còn làm mất QR.
        assertTrue("0901234567".equals(renewed.getPhoneNumber()));
        assertTrue("Matkhau123".equals(renewed.getPassword()));
        assertTrue("NEW".equals(renewed.getSecret()));
    }
}
