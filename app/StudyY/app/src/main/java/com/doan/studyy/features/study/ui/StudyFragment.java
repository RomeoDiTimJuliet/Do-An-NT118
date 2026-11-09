package com.doan.studyy.features.study.ui;

import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Lop cha cua 5 man hinh hoc ngoai app.
 *
 * <p>Chung mot {@link StudySessionController} de phien hoc, dong ho dem va
 * heartbeat khong bi mat khi chuyen man hinh. Cung cap hai thao tac dieu huong
 * ma luong nay can: toi man hinh tiep theo (khong cho back ve man hinh da qua)
 * va thoat han ve trang chu.
 */
public abstract class StudyFragment extends BaseScreenFragment {

    public StudyFragment() {
    }

    @NonNull
    protected StudySessionController controller() {
        return StudySessionController.get();
    }

    @NonNull
    protected NavController nav() {
        return NavHostFragment.findNavController(this);
    }

    /**
     * Di toi man hinh tiep theo va **bo man hinh hien tai** khoi back stack.
     *
     * <p>Neu khong pop, nguoi dung bam Back o man "dang hoc" se quay ve man
     * "cho up may" va luong bi roi vao trang thai khong ro rang.
     */
    protected void goTo(@IdRes int destinationId) {
        NavController controller = nav();
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(controller.getCurrentDestination() == null
                        ? R.id.studyout_nav
                        : controller.getCurrentDestination().getId(), true)
                .build();
        controller.navigate(destinationId, null, options);
    }

    /**
     * Thoat han khoi luong hoc ngoai app, ve trang chu.
     *
     * <p>Pop ve {@code cl_home_root} **khong bao gom** (inclusive = false) de
     * trang chu con nguyen tren back stack; navigate den chinh no voi
     * {@code launchSingleTop} nen khong sinh ban sao thu hai.
     *
     * <p>Khi trang chu khong co tren back stack (vi du mo app thang vao luong
     * hoc ngoai app), {@code popUpTo} khong tim thay dich den va Navigation bo
     * qua buoc pop — van navigate duoc.
     */
    protected void exitToHome() {
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.cl_home_root, false)
                .setLaunchSingleTop(true)
                .build();
        nav().navigate(R.id.cl_home_root, null, options);
    }

    /** Gan listener, bo qua neu view khong ton tai (layout co the thieu nut). */
    protected static void onClick(@Nullable View view, @NonNull Runnable action) {
        if (view != null) {
            view.setOnClickListener(v -> action.run());
        }
    }
}
