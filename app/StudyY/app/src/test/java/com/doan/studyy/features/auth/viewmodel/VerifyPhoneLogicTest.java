package com.doan.studyy.features.auth.viewmodel;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.auth.data.PendingVerification;

import org.junit.Test;

/**
 * Logic cua man "Xac minh so dien thoai".
 *
 * <p>Hai ham nay quyet dinh man hinh co ve duoc QR hay khong va co gui request
 * di khong, nen sai o day khong nem exception — no chi lam nut bam "khong co
 * tac dung", thu kho lan ra nhat.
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
        // Tai khoan dang ky tu truoc: chi co so + mat khau, phai xin secret moi.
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

        // Doi secret khong duoc lam mat so/mat khau — mat khau la thu duy nhat
        // de xin secret tiep neu nguoi dung con lam mat QR.
        assertTrue("0901234567".equals(renewed.getPhoneNumber()));
        assertTrue("Matkhau123".equals(renewed.getPassword()));
        assertTrue("NEW".equals(renewed.getSecret()));
    }
}
