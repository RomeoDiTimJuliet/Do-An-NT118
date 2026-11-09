package com.doan.studyy.core.navigation;

import android.view.View;
import android.widget.Toast;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;

import com.doan.studyy.R;

/**
 * Dieu khien thanh dieu huong duoi (4 tab) o {@code activity_main.xml}.
 *
 * <h3>Vi sao can lop nay</h3>
 * <p>Truoc day {@code SplashScreenController} an thanh dieu huong khi hien
 * splash roi **khong bao gio bat lai**, nen no bien mat vinh vien tren moi man
 * hinh. Ngoai ra khong co doan code nao gan su kien cho 4 tab, nen du co hien
 * ra thi bam cung khong lam gi.
 *
 * <p>Lop nay gom hai viec:
 * <ol>
 *   <li>Bat/tat thanh dieu huong theo man hinh dang mo. Chi module Trang chu
 *       moi hien; man dang nhap va luong hoc ngoai app can tran vien.</li>
 *   <li>Gan su kien cho tung tab. Tab nao chua co man hinh thi bao ro thay vi
 *       im lang khong phan hoi.</li>
 * </ol>
 */
public final class ScreenNavigator {

    /**
     * Man hinh thuoc module Trang chu — noi duy nhat hien thanh dieu huong.
     *
     * <p>Cac man dang nhap va luong hoc ngoai app can toan man hinh, khong nen
     * co thanh dieu huong chen ngang.
     */
    private static final int[] BOTTOM_NAV_DESTINATIONS = {
            R.id.cl_home_root,
            R.id.cl_home_view_all_root,
    };

    private ScreenNavigator() {
    }

    /**
     * Gan thanh dieu huong duoi cho {@code activity}.
     *
     * <p>Phai goi truoc khi {@code NavController.setGraph()} ly do: listener duoc
     * kich hoat ngay khi graph duoc dat, nho vay trang thai hien/an dung ngay tu
     * man hinh dau tien.
     */
    public static void bind(
            @NonNull AppCompatActivity activity,
            @NonNull NavController controller
    ) {

        View bottomNav = activity.findViewById(R.id.bottom_navigation);

        if (bottomNav == null) {
            return;
        }

        controller.addOnDestinationChangedListener((navController, destination, arguments) ->
                bottomNav.setVisibility(
                        isHomeDestination(destination.getId())
                                ? View.VISIBLE
                                : View.GONE
                )
        );

        onClick(activity, R.id.nav_btn_home, () -> openHome(controller));

        // Ba tab nay da co layout thiet ke nhung chua co fragment/man hinh that
        // (nav graph tuong ung dang rong). Bao ro thay vi de nut "chet".
        onClick(activity, R.id.nav_btn_flashcard,
                () -> comingSoon(activity, "Flashcard"));
        onClick(activity, R.id.nav_btn_exam,
                () -> comingSoon(activity, "Luyện đề"));
        onClick(activity, R.id.nav_btn_group,
                () -> comingSoon(activity, "Nhóm"));
    }

    /** Ve trang chu; bam lai khi dang o trang chu thi khong lam gi. */
    private static void openHome(@NonNull NavController controller) {

        if (controller.getCurrentDestination() != null
                && controller.getCurrentDestination().getId() == R.id.cl_home_root) {
            return;
        }

        NavRoutes.navigate(controller, R.id.cl_home_root);
    }

    private static void comingSoon(@NonNull AppCompatActivity activity, String name) {
        Toast.makeText(activity, name + " đang được phát triển", Toast.LENGTH_SHORT).show();
    }

    private static boolean isHomeDestination(@IdRes int destinationId) {

        for (int id : BOTTOM_NAV_DESTINATIONS) {
            if (id == destinationId) {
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
}
