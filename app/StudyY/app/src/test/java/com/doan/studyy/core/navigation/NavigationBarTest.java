package com.doan.studyy.core.navigation;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Thanh điều hướng dưới chỉ được có **một** bản, và nó phải biết tab nào đang chọn.
 *
 * <h3>Lỗi đã xảy ra</h3>
 * <p>Ba layout luyện đề ({@code s04_test_explore}, {@code s04_test_completed},
 * {@code s04_test_my_tests}) được xuất từ Figma kèm theo một thanh 4 tab vẽ sẵn
 * trong layout. {@code activity_main.xml} cũng có thanh điều hướng thật, nên khi
 * chạy người dùng thấy <b>hai</b> thanh chồng lên nhau: thanh thật nằm dưới cùng,
 * thanh tĩnh của Figma nằm ngay trên và che mất nội dung.
 *
 * <p>Thanh tĩnh đó còn ghi cứng
 * {@code android:textColor="@color/study_blue"} cho tab đang "active" trong bản
 * thiết kế, nên dù có xoá thanh thật thì màu tab vẫn sai.
 *
 * <h3>Bất biến được khoá</h3>
 * <ol>
 *   <li>Chỉ {@code item_navigation_bar.xml} được chứa nhãn của 4 tab.</li>
 *   <li>Trong thanh thật, <b>không</b> tab nào được đặt sẵn màu "đang chọn" —
 *       trạng thái đó do {@link ScreenNavigator} quyết định theo màn hình đang mở.
 *       Nếu để sẵn, mở tab Flashcard vẫn thấy tab Trang chủ sáng.</li>
 * </ol>
 */
public final class NavigationBarTest {

    private static final File LAYOUT_DIR = new File("src/main/res/layout");

    private static final File NAV_BAR = new File(LAYOUT_DIR, "item_navigation_bar.xml");

    /** Nhãn 4 tab, dùng để nhận ra thanh điều hướng vẽ sẵn trong layout màn hình. */
    private static final String[] TAB_LABELS = {
            "Trang chủ",
            "Flashcard",
            "Luyện đề",
            "Nhóm"
    };

    private static final Pattern TEXT_ATTR =
            Pattern.compile("android:text=\"([^\"]*)\"");

    @Test
    public void onlyTheSharedNavBarDrawsTabLabels() throws Exception {

        List<String> offenders = new ArrayList<>();

        File[] files = LAYOUT_DIR.listFiles();

        assertTrue("không đọc được res/layout", files != null);

        for (File file : files) {

            if (!file.getName().endsWith(".xml")) {
                continue;
            }

            // Thanh điều hướng thật là nơi duy nhất được vẽ nhãn tab.
            if (file.getName().equals(NAV_BAR.getName())) {
                continue;
            }

            String xml = new String(
                    Files.readAllBytes(file.toPath()),
                    StandardCharsets.UTF_8
            );

            int found = 0;

            Matcher m = TEXT_ATTR.matcher(xml);

            while (m.find()) {

                String text = m.group(1).trim();

                for (String label : TAB_LABELS) {
                    if (label.equals(text)) {
                        found++;
                        break;
                    }
                }
            }

            // Một nhãn trùng tên có thể là nội dung thật (ví dụ tiêu đề mục).
            // Từ 3 nhãn trở lên chắc chắn là thanh điều hướng chép nguyên khối.
            if (found >= 3) {
                offenders.add(file.getName() + " (" + found + "/4 nhãn tab)");
            }
        }

        assertTrue(
                "layout màn hình vẽ sẵn thanh điều hướng thứ hai — khi chạy sẽ có "
                        + "hai thanh chồng nhau: " + offenders,
                offenders.isEmpty()
        );
    }

    @Test
    public void sharedNavBarHasNoTabPreSelected() throws Exception {

        String xml = new String(
                Files.readAllBytes(NAV_BAR.toPath()),
                StandardCharsets.UTF_8
        );

        // Màu "đang chọn" (#6158EF) và màu chữ đậm không được đặt cứng trong XML:
        // trạng thái tab do ScreenNavigator.highlightTab() gán lúc chạy.
        assertTrue(
                "item_navigation_bar.xml đặt sẵn màu tab đang chọn — tab sẽ sáng "
                        + "sai khi người dùng chuyển sang tab khác. Màu chữ phải là "
                        + "@color/study_nav_idle cho cả 4 tab.",
                !xml.contains("@color/study_nav_active")
        );

        // Cả 4 tab phải dùng chung màu chờ, không tab nào được bold sẵn.
        int idleCount = count(xml, "@color/study_nav_idle");
        assertTrue(
                "thanh điều hướng phải đặt @color/study_nav_idle cho cả 4 tab, "
                        + "đang có " + idleCount,
                idleCount == 4
        );

        assertTrue(
                "không tab nào được bold sẵn trong XML — độ đậm do tab đang chọn quyết định",
                !xml.contains("android:textStyle=\"bold\"")
        );
    }

    private static int count(String haystack, String needle) {

        int n = 0;
        int from = 0;

        while (true) {
            int at = haystack.indexOf(needle, from);
            if (at < 0) {
                return n;
            }
            n++;
            from = at + needle.length();
        }
    }
}