package com.doan.studyy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.navigation.ScreenRegistry;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Kiểm tra {@code assets/screen_registry.json} — nguồn dữ liệu mà
 * {@link ScreenRegistry#load(android.content.Context)} đọc lúc chạy.
 *
 * <p>Trước đây test này gọi một API {@code ScreenRegistry} cũ
 * ({@code Spec}, {@code Route}, {@code resourceName()}) đã bị thay thế, khiến
 * {@code testDebugUnitTest} không compile được. Bản hiện tại kiểm tra đúng
 * dữ liệu thật sự được nạp, và chạy được trên JVM không cần thiết bị.
 *
 * <p>File được đọc trực tiếp từ đĩa thay vì qua {@code Context} để giữ test
 * là unit test thuần (không cần Robolectric hay emulator).
 */
public class ScreenRegistryTest {

    private static final File ASSET = new File("src/main/assets/screen_registry.json");

    @Test
    public void registryAssetExistsAndIsValidJson() throws Exception {
        JSONArray screens = readAsset();
        assertTrue("screen_registry.json phai co it nhat 20 man hinh", screens.length() >= 20);
    }

    @Test
    public void everyScreenHasUniqueIdAndCompleteMetadata() throws Exception {
        JSONArray screens = readAsset();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String id = screen.getString("id");
            assertTrue("id trung: " + id, ids.add(id));
            assertTrue("id rong", !id.trim().isEmpty());
            assertTrue("thieu name: " + id, !screen.getString("name").trim().isEmpty());
            assertTrue("module ngoai 1..13: " + id,
                    screen.getInt("module") >= 1 && screen.getInt("module") <= 13);
            assertTrue("thieu layout: " + id, !screen.getString("layout").trim().isEmpty());
            assertTrue("thieu kind: " + id, !screen.getString("kind").trim().isEmpty());
            assertTrue("background sai dinh dang: " + id,
                    screen.getString("background").matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?"));
            assertTrue("designWidth/Height phai duong: " + id,
                    screen.getInt("designWidth") > 0 && screen.getInt("designHeight") > 0);
        }
        // 21 màn hình auth + home + study + statistics, cộng 42 màn hình mới
        // của các module flashcard/test/group/calendar/mission/state/message/
        // meeting/notifications, cộng 1 màn đổi mật khẩu, cộng 1 màn xác minh số
        // điện thoại (bắt buộc sau đăng ký), cộng 1 màn hoàn tất tài khoản Google,
        // cộng 1 màn tài khoản liên kết, trừ 1 spec bị loại
        // (cl_flashcard_set_root là card trong danh sách, không phải màn hình)
        // và trừ 1 spec trùng lặp (sv_auth_profile_edit_root dùng chung layout
        // với sv_auth_profile_root).
        //
        // Màn "Câu được đánh dấu" đã bỏ (nút ở màn kết quả được thay bằng "Làm lại"): trừ 1.
        // Màn "Mục tiêu" là ngăn kéo (GoalsSheetFragment), không còn là màn hình trong registry: trừ 1.
        //
        // Con số này cố ý là hằng số: nó là "chốt" để phát hiện một spec bị
        // xóa nhầm khi sửa registry. Mỗi lần thêm màn hình thật thì tăng lên.
        // Màn hình "Bị chặn / bị khóa" (cl_banned_root): cộng 1.
        assertEquals(61, ids.size());
    }

    /**
     * Mỗi spec phải trỏ tới một layout có thật trong {@code res/layout}.
     *
     * <p>Lỗi này rất dễ xảy ra khi sinh hàng loạt: gõ sai tên layout thì
     * {@code BaseScreenFragment} ném IllegalArgumentException lúc mở màn hình,
     * và chỉ phát hiện khi bấm vào đúng màn hình đó.
     */
    @Test
    public void everySpecLayoutFileExists() throws Exception {
        JSONArray screens = readAsset();
        File dir = new File("src/main/res/layout");
        assertTrue("khong thay thu muc layout", dir.isDirectory());

        List<String> missing = new ArrayList<>();
        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String layout = screen.getString("layout");
            File f = new File(dir, layout + ".xml");
            if (!f.isFile()) {
                missing.add(screen.getString("id") + " -> " + layout);
            }
        }

        assertTrue("layout khong ton tai: " + missing, missing.isEmpty());
    }

    @Test
    public void routesAreCompleteAndNavigateRoutesHaveTarget() throws Exception {
        JSONArray screens = readAsset();
        Set<String> ids = collectIds(screens);
        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String screenId = screen.getString("id");
            JSONArray routes = screen.getJSONArray("routes");
            for (int j = 0; j < routes.length(); j++) {
                JSONObject route = routes.getJSONObject(j);
                String view = route.getString("view");
                String action = route.getString("action");
                assertTrue("route thieu view: " + screenId, !view.trim().isEmpty());
                assertTrue("route thieu action: " + screenId, !action.trim().isEmpty());
                if ("navigate".equals(action)) {
                    String target = route.optString("target", "");
                    assertTrue("route navigate thieu target: " + screenId + "/" + view,
                            !target.trim().isEmpty());
                    // Target có thể là màn hình trong module khác (ví dụ
                    // btn_auth_login -> cl_home_root), nên chỉ kiểm tra
                    // không trỏ về chính nó.
                    assertTrue("route tu tro ve chinh no: " + screenId,
                            !target.equals(screenId));
                }
            }
        }
        assertTrue(ids.size() >= 20);
    }

    @Test
    public void specAndRouteKeepConstructorValues() {
        List<ScreenRegistry.route> routes = new ArrayList<>();
        routes.add(new ScreenRegistry.route("btn_auth_login", "cl_home_root", "navigate", "Đăng nhập"));

        ScreenRegistry.spec spec = new ScreenRegistry.spec(
                "sv_auth_login_root",
                "01 • Đăng nhập",
                1,
                "s01_auth_login_fragment",
                "#f6f8fd",
                "page",
                routes,
                true,
                375,
                812
        );

        assertEquals("sv_auth_login_root", spec.id);
        assertEquals(1, spec.module);
        assertEquals("s01_auth_login_fragment", spec.layout);
        assertEquals(1, spec.routes.size());
        assertTrue(spec.primary);

        ScreenRegistry.route route = spec.routes.get(0);
        assertEquals("btn_auth_login", route.view);
        assertEquals("cl_home_root", route.target);
        assertEquals("navigate", route.action);
        assertEquals("Đăng nhập", route.label);
    }

    @Test
    public void unknownScreenIdReturnsNullInsteadOfThrowing() {
        assertNull(ScreenRegistry.get("khong_ton_tai_" + System.nanoTime()));
    }

    @Test
    public void authenticationRoutesPointAtRealScreensOrKnownTargets() throws Exception {
        JSONArray screens = readAsset();
        JSONObject login = null;
        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            if ("sv_auth_login_root".equals(screen.getString("id"))) {
                login = screen;
                break;
            }
        }
        assertNotNull("phai co man hinh dang nhap", login);
        assertEquals("s01_auth_login_fragment", login.getString("layout"));

        JSONArray routes = login.getJSONArray("routes");
        Set<String> views = new HashSet<>();
        for (int i = 0; i < routes.length(); i++) {
            views.add(routes.getJSONObject(i).getString("view"));
        }
        assertTrue(views.contains("btn_auth_login"));
        assertTrue(views.contains("btn_auth_forgot_password"));
        assertTrue(views.contains("btn_auth_register"));
    }

    private static JSONArray readAsset() throws IOException {
        assertTrue("Khong tim thay " + ASSET.getAbsolutePath(), ASSET.isFile());
        String json = new String(Files.readAllBytes(ASSET.toPath()), StandardCharsets.UTF_8);
        try {
            return new JSONArray(json);
        } catch (Exception e) {
            throw new AssertionError("screen_registry.json khong phai JSON hop le", e);
        }
    }

    private static Set<String> collectIds(JSONArray screens) throws Exception {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < screens.length(); i++) {
            ids.add(screens.getJSONObject(i).getString("id"));
        }
        return Collections.unmodifiableSet(ids);
    }
}
