package com.doan.studyy.data.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.network.GsonFactory;

import org.junit.Test;

public class UserTest {

    private static User parse(String json) {
        return GsonFactory.get().fromJson(json, User.class);
    }

    @Test
    public void readsFullProfileFromMeEndpoint() {
        User user = parse("{\"id\":12,\"phoneNumber\":\"0901234567\","
                + "\"email\":null,\"firstName\":\"An\",\"lastName\":\"Nguyễn\","
                + "\"phoneVerified\":true,\"totpEnabled\":true,\"hasPassword\":true}");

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
    public void readsEmailForAccountsThatRegisteredWithOne() {
        User user = parse("{\"id\":12,\"phoneNumber\":\"0901234567\","
                + "\"email\":\"an@example.com\",\"hasPassword\":true}");

        assertEquals("an@example.com", user.getEmail());
    }

    @Test
    public void handlesGoogleAccountWithoutPhoneNumber() {
        User user = parse("{\"id\":21,\"phoneNumber\":null,"
                + "\"email\":\"an.nguyen@gmail.com\",\"hasPassword\":false}");

        assertNull(user.getPhoneNumber());
        assertEquals("an.nguyen@gmail.com", user.getEmail());
        assertFalse(user.hasPassword());
    }

    @Test
    public void defaultsHasPasswordToTrueWhenFieldIsAbsent() {
        // Backend cũ không trả hasPassword; mặc định true để UI hiện "Đổi mật khẩu"
        // thay vì "Đặt mật khẩu" một cách sai.
        assertTrue(parse("{\"id\":1}").hasPassword());
    }

    @Test
    public void displayNameJoinsLastNameFirst() {
        User user = parse("{\"id\":1,\"lastName\":\"Đoàn Đăng\",\"firstName\":\"Nguyên\"}");
        assertEquals("Đoàn Đăng Nguyên", user.getDisplayName());
    }

    @Test
    public void displayNameFallsBackToEmailThenPhoneThenDefault() {
        assertEquals("an@gmail.com",
                parse("{\"id\":1,\"email\":\"an@gmail.com\"}").getDisplayName());

        assertEquals("0901234567",
                parse("{\"id\":1,\"phoneNumber\":\"0901234567\"}").getDisplayName());

        assertEquals("Người dùng StudyY", parse("{\"id\":1}").getDisplayName());
    }

    @Test
    public void initialsUseLastNameThenFirstName() {
        User user = parse("{\"id\":1,\"lastName\":\"đoàn đăng\",\"firstName\":\"nguyên\"}");
        assertEquals("ĐN", user.getInitials());
    }

    @Test
    public void initialsFallBackWhenNameIsMissing() {
        assertEquals("A", parse("{\"id\":1,\"email\":\"an@gmail.com\"}").getInitials());
        assertEquals("?", parse("{\"id\":1}").getInitials());
    }

    @Test
    public void blankNamesAreIgnoredWhenBuildingDisplayName() {
        User user = parse("{\"id\":1,\"lastName\":\"   \",\"firstName\":\"An\"}");
        assertEquals("An", user.getDisplayName());
    }

    @Test
    public void equalsAndHashCodeUseAllFields() {
        User first = parse("{\"id\":1,\"phoneVerified\":true}");
        User second = parse("{\"id\":1,\"phoneVerified\":true}");
        User different = parse("{\"id\":2,\"phoneVerified\":true}");

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertFalse(first.equals(different));
    }

    @Test
    public void toStringStaysReadable() {
        User user = parse("{\"id\":7,\"phoneNumber\":\"0901234567\"}");
        String text = user.toString();
        assertTrue(text.contains("id=7"));
        assertTrue(text.contains("0901234567"));
    }
}
