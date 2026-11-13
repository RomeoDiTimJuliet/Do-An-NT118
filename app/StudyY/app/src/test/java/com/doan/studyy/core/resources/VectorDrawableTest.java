package com.doan.studyy.core.resources;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Không được có {@code <vector>} nào thiếu {@code <path>}.
 *
 * <h3>Lỗi đã xảy ra</h3>
 * <p>Figma xuất hình ellipse (chấm tròn trang trí, vòng tròn nền, icon "3 chấm")
 * thành {@code <vector>} nhưng **bỏ mất {@code <path>}** — chỉ còn khai báo
 * khung. Lúc build không có cảnh báo gì; lỗi chỉ nổ khi màn hình chứa nó được
 * mở lần đầu:
 * <pre>
 * android.view.InflateException: Binary XML file … Error inflating class ImageView
 *   Caused by: Resources$NotFoundException: File res/drawable/ic_dot_yellow.xml
 *   Caused by: XmlPullParserException: no path defined
 * </pre>
 * <p>Vì vậy app có thể cài và mở bình thường, nhưng bấm vào một màn cụ thể là
 * crash. Có 7 file như vậy trong dự án; chúng không thể phát hiện bằng mắt vì
 * mã XML trông "đúng".
 *
 * <p>Test này đọc mọi {@code .xml} trong {@code res/drawable} và yêu cầu: nếu
 * có thẻ {@code <vector>} thì phải có ít nhất một thẻ {@code <path>}.
 */
public final class VectorDrawableTest {

    private static final File DRAWABLE_DIR = new File("src/main/res/drawable");

    @Test
    public void everyVectorHasAtLeastOnePath() throws Exception {

        File[] files = DRAWABLE_DIR.listFiles();

        assertTrue("không đọc được thư mục " + DRAWABLE_DIR.getAbsolutePath(),
                files != null);

        List<String> broken = new ArrayList<>();

        for (File file : files) {

            if (!file.getName().endsWith(".xml")) {
                continue;
            }

            String xml = new String(
                    Files.readAllBytes(file.toPath()),
                    StandardCharsets.UTF_8
            );

            if (!xml.contains("<vector")) {
                continue;
            }

            // Bo comment: co file ghi chu co chu "<path>" trong mo ta.
            String withoutComments = xml.replaceAll("(?s)<!--.*?-->", "");

            if (!withoutComments.contains("<path")) {
                broken.add(file.getName());
            }
        }

        assertTrue(
                "vector không có <path> — sẽ crash 'no path defined' khi inflate: "
                        + broken,
                broken.isEmpty()
        );
    }
}