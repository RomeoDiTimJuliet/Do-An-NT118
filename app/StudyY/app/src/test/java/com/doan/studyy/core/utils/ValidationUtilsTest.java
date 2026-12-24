package com.doan.studyy.core.utils;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Kiểm tra {@link ValidationUtils} khớp với ràng buộc backend.
 *
 * <p>Hai chỗ dễ lệch nhất: backend nhận **mọi** tên miền email (không chỉ
 * gmail.com) và số điện thoại phải đúng đầu số di động Việt Nam.
 */
public class ValidationUtilsTest {

    // ---------------------------------------------------------------- email

    @Test
    public void acceptsAnyDomainNotJustGmail() {
        assertTrue(ValidationUtils.isValidEmail("an@example.com"));
        assertTrue(ValidationUtils.isValidEmail("an.nguyen@company.vn"));
        assertTrue(ValidationUtils.isValidEmail("an+studyy@gmail.com"));
        assertTrue(ValidationUtils.isValidEmail("a_b-c%d@school.edu.vn"));
        assertTrue(ValidationUtils.isValidEmail("AN@EXAMPLE.COM"));
    }

    @Test
    public void rejectsMalformedEmail() {
        assertFalse(ValidationUtils.isValidEmail(null));
        assertFalse(ValidationUtils.isValidEmail(""));
        assertFalse(ValidationUtils.isValidEmail("an"));
        assertFalse(ValidationUtils.isValidEmail("an@"));
        assertFalse(ValidationUtils.isValidEmail("@example.com"));
        assertFalse(ValidationUtils.isValidEmail("an@example"));
        assertFalse(ValidationUtils.isValidEmail("an example@mail.com"));
        assertFalse(ValidationUtils.isValidEmail("an@exa mple.com"));
    }

    @Test
    public void deprecatedGmailHelperNowAcceptsAnyEmail() {
        // Tên cũ được giữ lại nhưng đã nới rộng, nếu không người dùng có email
        // công ty sẽ bị chặn ở màn hình đăng ký.
        assertTrue(ValidationUtils.isValidGmail("an@company.vn"));
    }

    // ---------------------------------------------------------------- phone

    @Test
    public void acceptsVietnameseMobilePrefixes() {
        assertTrue(ValidationUtils.isValidVietnamesePhoneNumber("0901234567"));
        assertTrue(ValidationUtils.isValidVietnamesePhoneNumber("0312345678"));
        assertTrue(ValidationUtils.isValidVietnamesePhoneNumber("0512345678"));
        assertTrue(ValidationUtils.isValidVietnamesePhoneNumber("0712345678"));
        assertTrue(ValidationUtils.isValidVietnamesePhoneNumber("0812345678"));
    }

    @Test
    public void rejectsWrongPhoneShapes() {
        assertFalse(ValidationUtils.isValidVietnamesePhoneNumber(null));
        assertFalse(ValidationUtils.isValidVietnamesePhoneNumber(""));
        assertFalse(ValidationUtils.isValidVietnamesePhoneNumber("1901234567"));
        assertFalse(ValidationUtils.isValidVietnamesePhoneNumber("0201234567"));
        assertFalse(ValidationUtils.isValidVietnamesePhoneNumber("090123456"));
        assertFalse(ValidationUtils.isValidVietnamesePhoneNumber("09012345678"));
        assertFalse(ValidationUtils.isValidVietnamesePhoneNumber("+84901234567"));
    }

    // -------------------------------------------------- username / identifier

    @Test
    public void identifierAcceptsPhoneOrEmail() {
        assertTrue(ValidationUtils.isValidUsernameOrContact("0901234567"));
        assertTrue(ValidationUtils.isValidUsernameOrContact("  an@example.com  "));
        assertTrue(ValidationUtils.isValidUsernameOrContact("0312345678"));
    }

    @Test
    public void identifierRejectsInvalidInput() {
        assertFalse(ValidationUtils.isValidUsernameOrContact(null));
        assertFalse(ValidationUtils.isValidUsernameOrContact("   "));
        assertFalse(ValidationUtils.isValidUsernameOrContact("090123456"));
        assertFalse(ValidationUtils.isValidUsernameOrContact("an@example"));
    }

    // ------------------------------------------------------------------ misc

    @Test
    public void allDigitsOnlyAcceptsNumbers() {
        assertTrue(ValidationUtils.isAllDigits("0901234567"));
        assertFalse(ValidationUtils.isAllDigits("090123456a"));
        assertFalse(ValidationUtils.isAllDigits(""));
        assertFalse(ValidationUtils.isAllDigits(null));
    }

    @Test
    public void passwordMatchingRequiresEqualNonEmptyValues() {
        assertTrue(ValidationUtils.isPasswordMatching("abc123", "abc123"));
        assertFalse(ValidationUtils.isPasswordMatching("abc123", "abc124"));
        assertFalse(ValidationUtils.isPasswordMatching(null, null));
        assertFalse(ValidationUtils.isPasswordMatching("abc", null));
    }
}
