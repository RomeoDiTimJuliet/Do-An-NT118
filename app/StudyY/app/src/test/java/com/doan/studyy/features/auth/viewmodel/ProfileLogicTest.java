package com.doan.studyy.features.auth.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.doan.studyy.R;

import org.junit.Test;

/**
 * Kiểm tra phần logic thuần của luồng hồ sơ / đổi mật khẩu.
 *
 * <p>Hai chỗ dưới đây là nơi dễ sai mà test bằng mắt không thấy:
 * <ul>
 *   <li>Tách một chuỗi tên thành họ + tên. Nếu tách sai, ghép lại không bằng
 *       chuỗi ban đầu và mỗi lần lưu tên lại bị trôi thêm một từ.</li>
 *   <li>Kiểm tra mật khẩu phía client. Quy tắc lệch backend thì hoặc chặn nhầm
 *       người dùng hợp lệ, hoặc để họ gửi đi rồi nhận lỗi khó hiểu.</li>
 * </ul>
 */
public final class ProfileLogicTest {

    // ------------------------------------------------------------ tách họ tên

    @Test
    public void splitsVietnameseThreePartName() {
        assertEquals("Nguyễn", ProfileViewModel.lastNameOf("Nguyễn Văn An"));
        assertEquals("Văn An", ProfileViewModel.firstNameOf("Nguyễn Văn An"));
    }

    @Test
    public void splittingRoundTripsForAnyName() {
        // Bất biến quan trọng: họ + " " + tên phải bằng chuỗi đã chuẩn hoá.
        // Sai bất biến này thì lưu tên nhiều lần sẽ làm tên bị trôi dần.
        String[] names = {
                "An",
                "Văn An",
                "Nguyễn Văn An",
                "Lê Thị Hồng Nhung",
                "  Nguyễn   Văn   An  ",
                "Đỗ",
        };

        for (String raw : names) {
            String last = ProfileViewModel.lastNameOf(raw);
            String first = ProfileViewModel.firstNameOf(raw);
            String rebuilt = last.isEmpty() ? first : last + " " + first;
            String normalized = raw.trim().replaceAll("\\s+", " ");
            assertEquals("tách rồi ghép lại phải bằng chuỗi gốc: " + raw, normalized, rebuilt);
        }
    }

    @Test
    public void singleWordNameBecomesFirstName() {
        // Một từ thì coi là tên riêng: họ rỗng. User.getDisplayName() ghép
        // họ + " " + tên nên vẫn hiển thị đúng "Đỗ".
        assertEquals("", ProfileViewModel.lastNameOf("Đỗ"));
        assertEquals("Đỗ", ProfileViewModel.firstNameOf("Đỗ"));
    }

    @Test
    public void emptyNameDoesNotCrash() {
        assertEquals("", ProfileViewModel.lastNameOf(""));
        assertEquals("", ProfileViewModel.firstNameOf(""));
        assertEquals("", ProfileViewModel.lastNameOf(null));
        assertEquals("", ProfileViewModel.firstNameOf(null));
    }

    @Test
    public void collapsesRepeatedSpaces() {
        assertEquals("Nguyễn", ProfileViewModel.lastNameOf("Nguyễn    Văn An"));
        assertEquals("Văn An", ProfileViewModel.firstNameOf("Nguyễn    Văn An"));
    }

    // -------------------------------------------------------- mật khẩu hợp lệ

    @Test
    public void validChangePasses() {
        assertNull(ChangePasswordViewModel.validationError(
                true, "Matkhau123", "Matkhaumoi456", "Matkhaumoi456", null));
    }

    @Test
    public void currentPasswordRequiredOnlyWhenAccountHasPassword() {
        assertEquals(Integer.valueOf(R.string.msg_auth_current_password_required),
                ChangePasswordViewModel.validationError(
                        true, "", "Matkhaumoi456", "Matkhaumoi456", null));

        // Tài khoản Google chưa có mật khẩu: bỏ trống mật khẩu hiện tại là đúng,
        // đây là lần đặt mật khẩu đầu tiên.
        assertNull(ChangePasswordViewModel.validationError(
                false, "", "Matkhaumoi456", "Matkhaumoi456", "123456"));
    }

    @Test
    public void rejectsWrongConfirmation() {
        assertEquals(Integer.valueOf(R.string.msg_auth_password_not_match),
                ChangePasswordViewModel.validationError(
                        true, "Matkhau123", "Matkhaumoi456", "Matkhaumoi457", null));
    }

    @Test
    public void rejectsTooShortAndTooLong() {
        // 7 ký tự: dưới mức backend yêu cầu (min = 8)
        assertEquals(Integer.valueOf(R.string.msg_auth_password_too_short),
                ChangePasswordViewModel.validationError(
                        true, "Matkhau123", "1234567", "1234567", null));

        // 73 ký tự: trên mức backend cho phép (max = 72)
        String tooLong = "a".repeat(73);
        assertEquals(Integer.valueOf(R.string.msg_auth_password_too_long),
                ChangePasswordViewModel.validationError(
                        true, "Matkhau123", tooLong, tooLong, null));
    }

    @Test
    public void acceptsBoundaryLengths() {
        String eight = "abcdefg1";
        String seventyTwo = "a".repeat(71) + "1";

        assertNull(ChangePasswordViewModel.validationError(
                true, "Matkhau123", eight, eight, null));
        assertNull(ChangePasswordViewModel.validationError(
                true, "Matkhau123", seventyTwo, seventyTwo, null));
    }

    @Test
    public void rejectsSameAsCurrent() {
        assertEquals(Integer.valueOf(R.string.msg_auth_password_same_as_old),
                ChangePasswordViewModel.validationError(
                        true, "Matkhau123", "Matkhau123", "Matkhau123", null));
    }

    @Test
    public void googleAccountWithoutPasswordNeedsSixDigitTotp() {
        Integer invalid = Integer.valueOf(R.string.msg_auth_linked_code_invalid);

        assertEquals(invalid, ChangePasswordViewModel.validationError(
                false, "", "Matkhaumoi456", "Matkhaumoi456", null));
        assertEquals(invalid, ChangePasswordViewModel.validationError(
                false, "", "Matkhaumoi456", "Matkhaumoi456", "12345"));
        assertEquals(invalid, ChangePasswordViewModel.validationError(
                false, "", "Matkhaumoi456", "Matkhaumoi456", "12a456"));
        assertNull(ChangePasswordViewModel.validationError(
                false, "", "Matkhaumoi456", "Matkhaumoi456", " 123456 "));
    }
}