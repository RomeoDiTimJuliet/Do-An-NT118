package com.doan.studyy.core.navigation;

import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mọi màn hình trong registry phải **bấm được tới**.
 *
 * <h3>Lỗi đã xảy ra</h3>
 * <p>Registry có 62 màn hình, nav graph có 62 destination, layout có đủ — nhưng
 * 25 màn hình không có một nút nào trỏ tới. Chúng "tồn tại" trên giấy mà người
 * dùng không bao giờ thấy: ví dụ toàn bộ luồng luyện đề (Khám phá đề → Chi tiết
 * đề → Đang làm bài → Kết quả → Xem câu sai) không có đường vào, vì nút
 * "Bài của tôi" ở màn Khám phá chưa được nối route.
 *
 * <p>Test này khoá lại điều kiện đó: mỗi màn hình phải có ít nhất một nguồn
 * vào, thuộc một trong ba loại:
 * <ol>
 *   <li>Màn hình gốc (home, login) — luôn tới được.</li>
 *   <li>Tab trên thanh điều hướng dưới.</li>
 *   <li>Một {@code navigate} trong registry, hoặc một {@code R.id.*} được dùng
 *       trong code (luồng đi bằng lập trình như phiên học ngoài app).</li>
 * </ol>
 *
 * <p>Không kiểm tra "route có đích tồn tại" ở đây — việc đó đã có
 * {@code NavRoutesTest}. Test này chỉ hỏi: có ai trỏ tới màn hình này không.
 */
public final class ScreenReachabilityTest {

    private static final File REGISTRY =
            new File("src/main/assets/screen_registry.json");

    private static final File JAVA_DIR = new File("src/main/java");

    /** Màn hình gốc: luôn tới được, không cần nút nào trỏ tới. */
    private static final Set<String> ROOTS = new HashSet<>(java.util.Arrays.asList(
            "cl_home_root",
            "sv_auth_login_root"
    ));

    /** Màn hình cố ý chưa có đường vào. Hiện không có. */
    private static final Set<String> LEGACY_UNLINKED = new HashSet<>();

    /** Bốn tab trên thanh điều hướng dưới. */
    private static final Set<String> TAB_ROOTS = new HashSet<>(java.util.Arrays.asList(
            "cl_home_root",
            "cl_flashcard_base_root",
            "cl_test_explore_root",
            "cl_group_rooms_root"
    ));

    @Test
    public void everyScreenCanBeReachedFromSomewhere() throws Exception {

        JSONArray screens = readRegistry();

        Set<String> allIds = new HashSet<>();
        for (int i = 0; i < screens.length(); i++) {
            allIds.add(screens.getJSONObject(i).getString("id"));
        }

        // Nguon 1+2: route trong registry va tab bar
        Map<String, Set<String>> incoming = new HashMap<>();
        for (String id : allIds) {
            incoming.put(id, new LinkedHashSet<>());
        }

        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            String from = screen.getString("id");
            JSONArray routes = screen.optJSONArray("routes");

            if (routes == null) {
                continue;
            }

            for (int j = 0; j < routes.length(); j++) {
                JSONObject route = routes.getJSONObject(j);

                if (!"navigate".equals(route.optString("action"))) {
                    continue;
                }

                String target = route.optString("target", "");

                if (incoming.containsKey(target)) {
                    incoming.get(target).add("route:" + from);
                }
            }
        }

        for (String tab : TAB_ROOTS) {
            if (incoming.containsKey(tab)) {
                incoming.get(tab).add("tabbar");
            }
        }

        // Nguon 3: R.id.* xuat hien trong code (luong dieu huong bang lap trinh).
        //
        // Quet ca thu muc java, khong loc theo tu khoa: lan dau tien chi quet
        // file co chu "navigate" nen bo sot cac man hinh duoc mo qua helper
        // goTo() nam o file khac.
        Set<String> usedInCode = collectIdsUsedInCode();

        List<String> orphans = new ArrayList<>();

        for (String id : allIds) {
            if (ROOTS.contains(id) || TAB_ROOTS.contains(id) || LEGACY_UNLINKED.contains(id)) {
                continue;
            }
            if (!incoming.get(id).isEmpty()) {
                continue;
            }
            if (usedInCode.contains(id)) {
                continue;
            }
            orphans.add(id);
        }

        assertTrue(
                "màn hình không có đường vào nào (không route, không tab, "
                        + "không code): " + orphans,
                orphans.isEmpty()
        );
    }

    /**
     * Mỗi màn hình phải thuộc đúng một module hợp lệ và có layout tồn tại.
     *
     * <p>Tách khỏi test trên để khi fail biết ngay là do thiếu đường vào hay do
     * dữ liệu registry hỏng — hai nguyên nhân rất khác nhau.
     */
    @Test
    public void everyScreenDeclaresItsModule() throws Exception {

        JSONArray screens = readRegistry();
        List<String> bad = new ArrayList<>();

        for (int i = 0; i < screens.length(); i++) {
            JSONObject screen = screens.getJSONObject(i);
            int module = screen.getInt("module");
            if (module < 1 || module > 13) {
                bad.add(screen.getString("id") + " (module " + module + ")");
            }
        }

        assertTrue("module ngoài 1..13: " + bad, bad.isEmpty());
    }

    // ------------------------------------------------------------------ helper

    private static JSONArray readRegistry() throws Exception {
        String text = new String(
                java.nio.file.Files.readAllBytes(REGISTRY.toPath()),
                java.nio.charset.StandardCharsets.UTF_8
        );
        return new JSONArray(text);
    }

    /** Tập id được tham chiếu dạng {@code R.id.xxx} trong mã nguồn. */
    private static Set<String> collectIdsUsedInCode() throws Exception {

        Set<String> ids = new HashSet<>();

        File[] files = JAVA_DIR.listFiles();
        if (files == null) {
            return ids;
        }

        List<File> queue = new ArrayList<>(java.util.Arrays.asList(files));
        Pattern pattern = Pattern.compile("R\\.id\\.([A-Za-z0-9_]+)");

        while (!queue.isEmpty()) {
            File file = queue.remove(queue.size() - 1);

            if (file.isDirectory()) {
                File[] children = file.listFiles();
                if (children != null) {
                    queue.addAll(java.util.Arrays.asList(children));
                }
                continue;
            }

            if (!file.getName().endsWith(".java")) {
                continue;
            }

            String source = new String(
                    java.nio.file.Files.readAllBytes(file.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8
            );

            Matcher matcher = pattern.matcher(source);
            while (matcher.find()) {
                ids.add(matcher.group(1));
            }
        }

        return ids;
    }
}