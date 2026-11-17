package com.doan.studyy.core.navigation;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Đăng xuất / đổi mật khẩu phải bỏ <b>toàn bộ</b> back stack.
 *
 * <p>Lỗi đã xảy ra: màn Hồ sơ nằm trong {@code auth_nav} nhưng được mở chồng lên
 * trang chủ. {@code popUpTo(auth_nav)} chỉ bỏ nhánh auth, trang chủ còn dưới đáy
 * nên bấm Back sau khi đăng xuất vẫn thấy giao diện đã đăng nhập.
 */
public final class LogoutBackStackTest {

    private static final File AUTH_UI =
            new File("src/main/java/com/doan/studyy/features/auth/ui");

    @Test
    public void profileAndChangePasswordClearWholeStack() throws Exception {
        for (String name : new String[]{"ProfileFragment.java", "ChangePasswordFragment.java"}) {
            String src = read(new File(AUTH_UI, name));
            assertTrue(name + " phải dùng NavRoutes.clearAll()", src.contains("NavRoutes.clearAll()"));
            assertFalse(name + " không được popUpTo(auth_nav) khi quay về đăng nhập",
                    src.contains("setPopUpTo(R.id.auth_nav"));
        }
    }

    @Test
    public void clearAllPopsRootGraph() throws Exception {
        String src = read(new File("src/main/java/com/doan/studyy/core/navigation/NavRoutes.java"));
        assertTrue(src.contains("setPopUpTo(R.id.main_nav, true)"));
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }
}
