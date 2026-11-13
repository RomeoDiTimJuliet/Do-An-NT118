package com.doan.studyy.core.navigation;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hai màn hình khác nhau không được kế thừa nhau.
 *
 * <h3>Lỗi đã xảy ra</h3>
 * <p>{@code AllFragment} (màn "Xem tất cả") khai báo {@code extends HomeFragment}
 * — chỉ để "dùng lại" chứ không có hành vi chung nào. Nhưng {@code HomeFragment}
 * gắn cứng layout Trang chủ bằng
 * {@code S02HomeFragmentBinding.bind(view)}. {@code AllFragment} gọi
 * {@code super.onViewCreated(...)} nên đoạn binding đó chạy trên layout của màn
 * "Xem tất cả"; layout này không có {@code btn_home_avatar}, nên View Binding
 * ném ngay:
 * <pre>
 * NullPointerException: Missing required view with ID:
 *     com.doan.studyy:id/btn_home_avatar
 *     at S02HomeFragmentBinding.bind(S02HomeFragmentBinding.java:283)
 *     at HomeFragment.onViewCreated(HomeFragment.java:27)
 *     at AllFragment.onViewCreated(AllFragment.java:23)
 * </pre>
 * <p>Hậu quả: bấm "Xem tất cả" là app thoát. Lỗi không lộ ra lúc build vì kiểu
 * Java hoàn toàn hợp lệ — chỉ sai về ngữ nghĩa.
 *
 * <h3>Vì sao kế thừa là sai ở đây</h3>
 * <p>{@code BaseScreenFragment} tự inflate layout theo tên destination trong
 * {@code screen_registry.json}. Mỗi màn hình đã có sẵn cơ chế dùng chung
 * (inflate + gắn route) ở lớp cha chung đó. Nếu một destination kế thừa một
 * destination khác, lớp con luôn thừa hưởng binding của lớp cha — trong khi
 * binding đó chỉ đúng cho layout của lớp cha.
 *
 * <p>Test này đọc {@code android:name} trong mọi file {@code res/navigation} để
 * biết lớp nào là destination, rồi kiểm tra chuỗi {@code extends} của từng lớp.
 */
public final class ScreenInheritanceTest {

    private static final File JAVA_DIR = new File("src/main/java");
    private static final File NAV_DIR = new File("src/main/res/navigation");

    private static final Pattern NAV_CLASS =
            Pattern.compile("android:name=\"([A-Za-z0-9_.]+)\"");

    private static final Pattern CLASS_DECL =
            Pattern.compile("\\bclass\\s+([A-Za-z0-9_]+)\\s+extends\\s+([A-Za-z0-9_.]+)");

    @Test
    public void noScreenDestinationExtendsAnotherScreenDestination() throws Exception {

        Map<String, File> sources = new HashMap<>();
        for (File file : allJavaFiles()) {
            sources.put(file.getName().replace(".java", ""), file);
        }

        Set<String> destinationNames = new HashSet<>();

        for (File nav : navigationFiles()) {

            String xml = new String(
                    Files.readAllBytes(nav.toPath()),
                    StandardCharsets.UTF_8
            );

            Matcher m = NAV_CLASS.matcher(xml);

            while (m.find()) {
                String name = m.group(1);

                // <fragment android:name> là destination; action/custom cũng có
                // android:name nhưng chúng ta chỉ cần tên lớp.
                if (!name.startsWith("com.doan.studyy.")) {
                    continue;
                }

                destinationNames.add(name.substring(name.lastIndexOf('.') + 1));
            }
        }

        assertTrue("không đọc được destination nào trong res/navigation",
                !destinationNames.isEmpty());

        List<String> violations = new ArrayList<>();

        for (String name : destinationNames) {

            File source = sources.get(name);

            if (source == null) {
                continue;
            }

            String code = new String(
                    Files.readAllBytes(source.toPath()),
                    StandardCharsets.UTF_8
            );

            Matcher m = CLASS_DECL.matcher(code);

            if (!m.find()) {
                continue;
            }

            String parent = m.group(2);
            String parentSimple = parent.substring(parent.lastIndexOf('.') + 1);

            if (destinationNames.contains(parentSimple)) {
                violations.add(name + " extends " + parentSimple);
            }
        }

        assertTrue(
                "màn hình kế thừa màn hình khác — lớp con sẽ dùng binding/layout "
                        + "của lớp cha và crash 'Missing required view': " + violations,
                violations.isEmpty()
        );
    }

    private static List<File> navigationFiles() {

        List<File> out = new ArrayList<>();

        File[] files = NAV_DIR.listFiles();

        if (files == null) {
            return out;
        }

        for (File f : files) {
            if (f.getName().endsWith(".xml")) {
                out.add(f);
            }
        }

        return out;
    }

    private static List<File> allJavaFiles() {

        List<File> out = new ArrayList<>();
        List<File> queue = new ArrayList<>();

        File[] roots = JAVA_DIR.listFiles();

        if (roots != null) {
            queue.addAll(java.util.Arrays.asList(roots));
        }

        while (!queue.isEmpty()) {

            File file = queue.remove(queue.size() - 1);

            if (file.isDirectory()) {
                File[] children = file.listFiles();
                if (children != null) {
                    queue.addAll(java.util.Arrays.asList(children));
                }
                continue;
            }

            if (file.getName().endsWith(".java")) {
                out.add(file);
            }
        }

        return out;
    }
}