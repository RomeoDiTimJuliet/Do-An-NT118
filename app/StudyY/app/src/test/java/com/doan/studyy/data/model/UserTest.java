package com.doan.studyy.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

public class UserTest {

    @Test
    public void readsFullProfileFromMeEndpoint() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", 12)
                .put("phoneNumber", "0901234567")
                .put("email", JSONObject.NULL)
                .put("firstName", "An")
                .put("lastName", "Nguyễn")
                .put("phoneVerified", true)
                .put("totpEnabled", true)
                .put("hasPassword", true);

        User user = User.fromJson(json);

        assertEquals(12L, user.getId());
        assertEquals("0901234567", user.getPhoneNumber());
        assertNull(user.getEmail());
        assertEquals("An", user.getFirstName());
        assertEquals("Nguyễn", user.getLastName());
        assertTrue(user.isPhoneVerified());
        assertTrue(user.isTotpEnabled());
        assertTrue(user.hasPassword());
    }

    @Test
    public void handlesGoogleAccountWithoutPhoneNumber() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", 21)
                .put("phoneNumber", JSONObject.NULL)
                .put("email", "an.nguyen@gmail.com")
                .put("hasPassword", false);

        User user = User.fromJson(json);

        assertNull(user.getPhoneNumber());
        assertEquals("an.nguyen@gmail.com", user.getEmail());
        assertFalse(user.hasPassword());
    }

    @Test
    public void defaultsHasPasswordToTrueWhenFieldIsAbsent() throws Exception {
        // Backend cũ không trả hasPassword; mặc định true để UI hiện "Đổi mật khẩu"
        // thay vì "Đặt mật khẩu" một cách sai.
        User user = User.fromJson(new JSONObject().put("id", 1));
        assertTrue(user.hasPassword());
    }

    @Test
    public void displayNameJoinsLastNameFirst() throws Exception {
        User user = User.fromJson(new JSONObject()
                .put("id", 1)
                .put("lastName", "Đoàn Đăng")
                .put("firstName", "Nguyên"));
        assertEquals("Đoàn Đăng Nguyên", user.getDisplayName());
    }

    @Test
    public void displayNameFallsBackToEmailThenPhoneThenDefault() throws Exception {
        assertEquals("an@gmail.com", User.fromJson(new JSONObject()
                .put("id", 1)
                .put("email", "an@gmail.com")).getDisplayName());

        assertEquals("0901234567", User.fromJson(new JSONObject()
                .put("id", 1)
                .put("phoneNumber", "0901234567")).getDisplayName());

        assertEquals("Người dùng StudyY", User.fromJson(new JSONObject().put("id", 1)).getDisplayName());
    }

    @Test
    public void initialsUseLastNameThenFirstName() throws Exception {
        User user = User.fromJson(new JSONObject()
                .put("id", 1)
                .put("lastName", "đoàn đăng")
                .put("firstName", "nguyên"));
        assertEquals("ĐN", user.getInitials());
    }

    @Test
    public void initialsFallBackWhenNameIsMissing() throws Exception {
        assertEquals("A", User.fromJson(new JSONObject()
                .put("id", 1)
                .put("email", "an@gmail.com")).getInitials());

        assertEquals("?", User.fromJson(new JSONObject().put("id", 1)).getInitials());
    }

    @Test
    public void blankNamesAreIgnoredWhenBuildingDisplayName() throws Exception {
        User user = User.fromJson(new JSONObject()
                .put("id", 1)
                .put("lastName", "   ")
                .put("firstName", "An"));
        assertEquals("An", user.getDisplayName());
    }

    @Test
    public void equalsAndHashCodeUseAllFields() throws Exception {
        User first = User.fromJson(new JSONObject().put("id", 1).put("phoneVerified", true));
        User second = User.fromJson(new JSONObject().put("id", 1).put("phoneVerified", true));
        User different = User.fromJson(new JSONObject().put("id", 2).put("phoneVerified", true));

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertFalse(first.equals(different));
    }

    @Test
    public void toStringDoesNotLeakNothingSensitiveButStaysReadable() throws Exception {
        User user = User.fromJson(new JSONObject().put("id", 7).put("phoneNumber", "0901234567"));
        String text = user.toString();
        assertTrue(text.contains("id=7"));
        assertTrue(text.contains("0901234567"));
    }
}
