package com.doan.studyy.core.navigation;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.ColorInt;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.TextViewCompat;
import androidx.navigation.NavController;

import com.doan.studyy.R;

/**
 * Điều khiển thanh điều hướng dưới (4 tab) ở {@code activity_main.xml}.
 *
 * <p>Ba việc:
 * <ol>
 *   <li>Bật/tắt thanh điều hướng theo màn hình đang mở: chỉ hiện ở các tab
 *       chính, ẩn ở màn đăng nhập và luồng học ngoài app (cần toàn màn hình).</li>
 *   <li>Gắn sự kiện cho từng tab.</li>
 *   <li><b>Tô sáng tab đang chọn.</b> Trước đây không ai làm việc này: layout
 *       ghi cứng {@code textColor="@color/study_blue"} cho tab Trang chủ, nên
 *       bấm sang Flashcard / Luyện đề / Nhóm vẫn thấy tab Trang chủ sáng.</li>
 * </ol>
 *
 * <h3>Cách tô sáng</h3>
 * <p>Đo trên bản thiết kế ({@code design/screenshots/figma/}):
 * <ul>
 *   <li>chữ tab đang chọn: {@code #6158EF} + bold;</li>
 *   <li>chữ tab thường: {@code #5F6B84}, không bold;</li>
 *   <li>viền pill nền phía sau icon: {@code #EDEBFF}, trượt sang tab đang chọn.</li>
 * </ul>
 *
 * <p>Icon <b>không</b> đổi màu theo tab (mỗi icon có màu riêng trong thiết kế);
 * chỉ riêng icon Trang chủ đổi giữa xám và tím nên phải tint.
 */
public final class ScreenNavigator {

    /** Tab Trang chủ — cũng là màn hình mặc định khi đăng nhập. */
    private static final int TAB_HOME = R.id.cl_home_root;

    /** Tab Flashcard. */
    private static final int TAB_FLASHCARD = R.id.cl_flashcard_base_root;

    /** Tab Luyện đề. */
    private static final int TAB_TEST = R.id.cl_test_explore_root;

    /** Tab Nhóm. */
    private static final int TAB_GROUP = R.id.cl_group_rooms_root;

    /**
     * Các màn hình cấp 2 của tab Luyện đề. Figma vẽ chung trong cùng khung có
     * thanh điều hướng, và tab "Luyện đề" vẫn phải sáng khi ở các màn này.
     */
    private static final int[] TAB_TEST_CHILDREN = {
            R.id.cl_test_my_tests_root,
            R.id.cl_test_completed_root
    };

    /**
     * Các màn hình cấp 2 của tab Nhóm. Màn chi tiết nhóm KHÔNG có thanh điều
     * hướng (Figma 422:1380 không vẽ), chỉ màn danh sách phòng và các màn con
     * của nó mới giữ thanh.
     */
    private static final int[] TAB_GROUP_CHILDREN = {};

    /** Màu chữ tab đang chọn — đo trên ảnh Figma. */
    @ColorInt
    private static final int COLOR_ACTIVE = 0xFF6158EF;

    /** Màu chữ tab thường — đo trên ảnh Figma. */
    @ColorInt
    private static final int COLOR_IDLE = 0xFF5F6B84;

    /** Icon Trang chủ đổi màu theo trạng thái (thiết kế: xám khi thường, tím khi chọn). */
    @ColorInt
    private static final int ICON_HOME_IDLE = 0xFF8794A9;

    private ScreenNavigator() {
    }

    /**
     * Gắn thanh điều hướng dưới cho {@code activity}.
     *
     * <p>Phải gọi trước {@code NavController.setGraph()}: listener được kích
     * hoạt ngay khi graph được đặt, nhờ vậy trạng thái hiện/ẩn đúng ngay từ màn
     * hình đầu tiên.
     */
    public static void bind(
            @NonNull AppCompatActivity activity,
            @NonNull NavController controller
    ) {

        View bottomNav = activity.findViewById(R.id.bottom_navigation);

        if (bottomNav == null) {
            return;
        }

        controller.addOnDestinationChangedListener((navController, destination, arguments) -> {

            int id = destination.getId();

            bottomNav.setVisibility(showsBottomNav(id) ? View.VISIBLE : View.GONE);

            // Màn không có thanh điều hướng thì không còn tab nào để tô sáng.
            if (showsBottomNav(id)) {
                highlightTab(activity, id);
            }
        });

        onClick(activity, R.id.nav_btn_home, () -> switchTab(controller, TAB_HOME));
        onClick(activity, R.id.nav_btn_flashcard, () -> switchTab(controller, TAB_FLASHCARD));
        onClick(activity, R.id.nav_btn_exam, () -> switchTab(controller, TAB_TEST));
        onClick(activity, R.id.nav_btn_group, () -> switchTab(controller, TAB_GROUP));
    }

    /**
     * Tô sáng đúng tab của {@code destinationId}: đổi màu chữ, độ đậm, và
     * trượt viền pill về tâm tab đó.
     */
    private static void highlightTab(@NonNull AppCompatActivity activity, @IdRes int destinationId) {

        int activeTab = tabOf(destinationId);

        int[] buttons = {
                R.id.nav_btn_home,
                R.id.nav_btn_flashcard,
                R.id.nav_btn_exam,
                R.id.nav_btn_group
        };

        int[] tabs = {TAB_HOME, TAB_FLASHCARD, TAB_TEST, TAB_GROUP};

        View activeView = null;

        for (int i = 0; i < buttons.length; i++) {

            TextView button = activity.findViewById(buttons[i]);

            if (button == null) {
                continue;
            }

            boolean active = tabs[i] == activeTab;

            button.setTextColor(active ? COLOR_ACTIVE : COLOR_IDLE);
            button.setTypeface(
                    button.getTypeface(),
                    active ? Typeface.BOLD : Typeface.NORMAL
            );

            if (tabs[i] == TAB_HOME) {
                tintHomeIcon(button, active ? COLOR_ACTIVE : ICON_HOME_IDLE);
            }

            if (active) {
                activeView = button;
            }
        }

        moveIndicator(activity, activeView);
    }

    /**
     * Trượt {@code nav_indicator} về tâm ngang của {@code activeView}.
     *
     * <p>Dùng {@code post} vì lúc listener chạy, thanh điều hướng vừa được đặt
     * {@code VISIBLE} nên chưa có kích thước đo — tính ngay sẽ ra 0.
     */
    private static void moveIndicator(
            @NonNull AppCompatActivity activity,
            @NonNull View activeView
    ) {

        View indicator = activity.findViewById(R.id.nav_indicator);

        if (indicator == null) {
            return;
        }

        indicator.post(() -> {

            if (activeView.getWidth() <= 0) {
                return;
            }

            float centerX = activeView.getX() + activeView.getWidth() / 2f;
            float targetX = centerX - indicator.getWidth() / 2f;
            float minX = 0f;
            float maxX = Math.max(0f, ((View) indicator.getParent()).getWidth()
                    - indicator.getWidth());

            indicator.setTranslationX(Math.max(minX, Math.min(maxX, targetX)));
        });
    }

    /**
     * Tab chứa {@code destinationId}.
     *
     * <p>Màn hình con của một tab phải giữ tab đó sáng — ví dụ "Bộ kiểm tra của
     * tôi" nằm trong {@code test_nav} nên tab Luyện đề vẫn là tab hiện tại.
     */
    @IdRes
    private static int tabOf(@IdRes int destinationId) {

        if (destinationId == TAB_HOME || destinationId == R.id.cl_home_view_all_root) {
            return TAB_HOME;
        }

        if (destinationId == TAB_FLASHCARD) {
            return TAB_FLASHCARD;
        }

        if (destinationId == TAB_TEST) {
            return TAB_TEST;
        }

        for (int child : TAB_TEST_CHILDREN) {
            if (destinationId == child) {
                return TAB_TEST;
            }
        }

        if (destinationId == TAB_GROUP) {
            return TAB_GROUP;
        }

        for (int child : TAB_GROUP_CHILDREN) {
            if (destinationId == child) {
                return TAB_GROUP;
            }
        }

        return 0;
    }

    /** Đổi màu icon của tab Trang chủ (vector drawable phải được tint qua compat). */
    private static void tintHomeIcon(@NonNull TextView button, @ColorInt int color) {

        // setCompoundDrawableTintList của AppCompat lo cả vector drawable và
        // state list, không phải tự mutate/wrap như cách thủ công.
        TextViewCompat.setCompoundDrawableTintList(
                button,
                ColorStateList.valueOf(color)
        );
    }

    /**
     * Chuyển tab.
     *
     * <p>Dùng {@code popUpTo} về màn hình gốc của {@code main_nav} để back stack
     * không phình ra khi bấm qua lại giữa các tab. Nếu không pop, bấm
     * Flashcard -> Nhóm -> Flashcard sẽ chồng 3 màn hình và phím Back phải bấm
     * nhiều lần mới thoát.
     */
    private static void switchTab(@NonNull NavController controller, @IdRes int destinationId) {

        if (controller.getCurrentDestination() != null
                && controller.getCurrentDestination().getId() == destinationId) {
            return;
        }

        NavRoutes.navigateToTab(controller, destinationId);
    }

    /**
     * Màn hình nào hiện thanh điều hướng dưới.
     *
     * <p>Chỉ các màn hình gốc của 4 tab và 2 màn con của tab Luyện đề (Figma vẽ
     * chung trong khung có thanh điều hướng). Màn hình con khác (ví dụ chi tiết
     * bộ thẻ, chi tiết nhóm, phòng gọi) ẩn đi để có tối đa không gian đọc, và để
     * người dùng không vô tình nhảy sang tab khác giữa luồng dang dở.
     */
    private static boolean showsBottomNav(@IdRes int destinationId) {

        if (destinationId == TAB_HOME
                || destinationId == TAB_FLASHCARD
                || destinationId == TAB_TEST
                || destinationId == TAB_GROUP
                || destinationId == R.id.cl_home_view_all_root) {
            return true;
        }

        for (int child : TAB_TEST_CHILDREN) {
            if (destinationId == child) {
                return true;
            }
        }

        return false;
    }

    private static void onClick(
            @NonNull AppCompatActivity activity,
            @IdRes int viewId,
            @NonNull Runnable action
    ) {

        View view = activity.findViewById(viewId);

        if (view != null) {
            view.setOnClickListener(v -> action.run());
        }
    }

    /** Hiển thị thông báo cho tính năng chưa làm. */
    public static void comingSoon(@NonNull AppCompatActivity activity, @NonNull String name) {
        Toast.makeText(activity, name + " đang được phát triển", Toast.LENGTH_SHORT).show();
    }
}