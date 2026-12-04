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
 * Dieu khien thanh dieu huong duoi (4 tab) o {@code activity_main.xml}.
 *
 * <p>Ba viec:
 * <ol>
 *   <li>Bat/tat thanh dieu huong theo man hinh dang mo: chi hien o cac tab
 *       chinh, an o man dang nhap va luong hoc ngoai app (can toan man hinh).</li>
 *   <li>Gan su kien cho tung tab.</li>
 *   <li><b>To sang tab dang chon.</b> Truoc day khong ai lam viec nay: layout
 *       ghi cung {@code textColor="@color/study_blue"} cho tab Trang chu, nen
 *       bam sang Flashcard / Luyen de / Nhom van thay tab Trang chu sang.</li>
 * </ol>
 *
 * <h3>Cach to sang</h3>
 * <p>Do tren ban thiet ke ({@code design/screenshots/figma/}):
 * <ul>
 *   <li>chu tab dang chon: {@code #6158EF} + bold;</li>
 *   <li>chu tab thuong: {@code #5F6B84}, khong bold;</li>
 *   <li>vien pill nen phia sau icon: {@code #EDEBFF}, truot sang tab dang chon.</li>
 * </ul>
 *
 * <p>Icon <b>khong</b> doi mau theo tab (moi icon co mau rieng trong thiet ke);
 * chi rieng icon Trang chu doi giua xam va tim nen phai tint.
 */
public final class ScreenNavigator {

    /** Tab Trang chu — cung la man hinh mac dinh khi dang nhap. */
    private static final int TAB_HOME = R.id.cl_home_root;

    /** Tab Flashcard. */
    private static final int TAB_FLASHCARD = R.id.cl_flashcard_base_root;

    /** Tab Luyen de. */
    private static final int TAB_TEST = R.id.cl_test_explore_root;

    /** Tab Nhom. */
    private static final int TAB_GROUP = R.id.cl_group_rooms_root;

    /**
     * Cac man hinh cap 2 cua tab Luyen de. Figma ve chung trong cung khung co
     * thanh dieu huong, va tab "Luyen de" van phai sang khi o cac man nay.
     */
    private static final int[] TAB_TEST_CHILDREN = {
            R.id.cl_test_my_tests_root,
            R.id.cl_test_completed_root
    };

    /**
     * Cac man hinh cap 2 cua tab Nhom. Man chi tiet nhom KHONG co thanh dieu
     * huong (Figma 422:1380 khong ve), chi man danh sach phong va cac man con
     * cua no moi giu thanh.
     */
    private static final int[] TAB_GROUP_CHILDREN = {};

    /** Mau chu tab dang chon — do tren anh Figma. */
    @ColorInt
    private static final int COLOR_ACTIVE = 0xFF6158EF;

    /** Mau chu tab thuong — do tren anh Figma. */
    @ColorInt
    private static final int COLOR_IDLE = 0xFF5F6B84;

    /** Icon Trang chu doi mau theo trang thai (thiet ke: xam khi thuong, tim khi chon). */
    @ColorInt
    private static final int ICON_HOME_IDLE = 0xFF8794A9;

    private ScreenNavigator() {
    }

    /**
     * Gan thanh dieu huong duoi cho {@code activity}.
     *
     * <p>Phai goi truoc {@code NavController.setGraph()}: listener duoc kich
     * hoat ngay khi graph duoc dat, nho vay trang thai hien/an dung ngay tu man
     * hinh dau tien.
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

            // Man khong co thanh dieu huong thi khong con tab nao de to sang.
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
     * To sang dung tab cua {@code destinationId}: doi mau chu, do dam, va
     * truot vien pill ve tam tab do.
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
     * Truot {@code nav_indicator} ve tam ngang cua {@code activeView}.
     *
     * <p>Dung {@code post} vi luc listener chay, thanh dieu huong vua duoc dat
     * {@code VISIBLE} nen chua co kich thuoc do — tinh ngay se ra 0.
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
     * Tab chua {@code destinationId}.
     *
     * <p>Man hinh con cua mot tab phai giu tab do sang — vi du "Bo kiem tra cua
     * toi" nam trong {@code test_nav} nen tab Luyen de van la tab hien tai.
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

    /** Doi mau icon cua tab Trang chu (vector drawable phai duoc tint qua compat). */
    private static void tintHomeIcon(@NonNull TextView button, @ColorInt int color) {

        // setCompoundDrawableTintList cua AppCompat lo ca vector drawable va
        // state list, khong phai tu mutate/wrap nhu cach thu cong.
        TextViewCompat.setCompoundDrawableTintList(
                button,
                ColorStateList.valueOf(color)
        );
    }

    /**
     * Chuyen tab.
     *
     * <p>Dung {@code popUpTo} ve man hinh goc cua {@code main_nav} de back stack
     * khong phinh ra khi bam qua lai giua cac tab. Neu khong pop, bam
     * Flashcard -> Nhom -> Flashcard se chong 3 man hinh va phim Back phai bam
     * nhieu lan moi thoat.
     */
    private static void switchTab(@NonNull NavController controller, @IdRes int destinationId) {

        if (controller.getCurrentDestination() != null
                && controller.getCurrentDestination().getId() == destinationId) {
            return;
        }

        NavRoutes.navigateToTab(controller, destinationId);
    }

    /**
     * Man hinh nao hien thanh dieu huong duoi.
     *
     * <p>Chi cac man hinh goc cua 4 tab va 2 man con cua tab Luyen de (Figma ve
     * chung trong khung co thanh dieu huong). Man hinh con khac (vi du chi tiet
     * bo the, chi tiet nhom, phong goi) an di de co toi da khong gian doc, va de
     * nguoi dung khong vo tinh nhay sang tab khac giua luong dang do.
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

    /** Hien thi thong bao cho tinh nang chua lam. */
    public static void comingSoon(@NonNull AppCompatActivity activity, @NonNull String name) {
        Toast.makeText(activity, name + " đang được phát triển", Toast.LENGTH_SHORT).show();
    }
}