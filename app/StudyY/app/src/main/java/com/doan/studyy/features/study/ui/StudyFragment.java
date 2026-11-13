package com.doan.studyy.features.study.ui;

import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.Lifecycle;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.data.model.StudySessionStatus;
import com.doan.studyy.features.study.data.StudySessionController;
import com.doan.studyy.features.study.tracking.StudyScreenBrightness;
import com.doan.studyy.features.study.tracking.StudyTrackingService;

/**
 * Lop cha cua 5 man hinh hoc ngoai app.
 *
 * <p>Chung mot {@link StudySessionController} de phien hoc, dong ho dem va
 * heartbeat khong bi mat khi chuyen man hinh. Cung cap hai thao tac dieu huong
 * ma luong nay can: toi man hinh tiep theo (khong cho back ve man hinh da qua)
 * va thoat han ve trang chu.
 *
 * <h3>Ai giu cam bien</h3>
 * <p>**Khong** fragment nao dang ky cam bien nua. Viec do thuoc ve
 * {@link StudyTrackingService} (foreground service song ca khi man hinh tat) —
 * xem javadoc o do. Cac fragment chi **quan sat trang thai phien** de biet nen
 * hien man hinh nao.
 *
 * <p>Ly do: co che tinh gio la "che phan tren dien thoai giong luc goi dien",
 * nen he dieu hanh se tat man hinh. Man hinh tat keo theo {@code onPause} cua
 * fragment; neu cam bien nam trong fragment thi bi huy dung luc can nhat.
 *
 * <h3>Dieu huong theo trang thai</h3>
 * <p>Server la nguon su that: app khong tu doi man hinh khi cam bien bao, ma
 * doi khi **server tra status tuong ung**. Nho vay khi man hinh tat (khong
 * navigate duoc) trang thai van dung, va khi man hinh sang lai thi app nhay
 * thang toi man hinh khop voi thuc te — ke ca khi nguoi dung da hoc 30 phut
 * trong luc man hinh tat.
 *
 * <p>Khong navigate khi fragment chua {@code RESUMED}: luc man hinh tat,
 * activity da {@code onSaveInstanceState} va navigate se nem
 * {@code IllegalStateException}. {@link #onResume()} lo phan dong bo lai.
 */
public abstract class StudyFragment extends BaseScreenFragment {

    /** Da yeu cau thoat nhung fragment chua RESUMED. */
    private boolean pendingExit;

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
     * Bat dau quan sat phien: giu foreground service dung trang thai va dieu
     * huong toi man hinh khop voi status server.
     *
     * <p>Goi mot lan trong {@code onViewCreated}.
     */
    protected void observeSession() {
        controller().getSession().observe(getViewLifecycleOwner(), session -> {
            if (session == null) {
                return;
            }
            applyTrackingState(session);
            if (isResumedNow()) {
                followSessionStatus();
            }
        });
    }

    /**
     * Man hinh tuong ung voi status, hoac {@code 0} neu fragment nay khong tu
     * chuyen di dau (man hinh dau va man hinh tong ket).
     */
    @IdRes
    protected int destinationForStatus(@NonNull StudySessionStatus status) {
        return 0;
    }

    /**
     * Chuyen toi man hinh khop voi status hien tai (neu khac man hinh dang mo).
     *
     * <p>Goi trong {@code onResume}: sau khi man hinh tat roi sang lai, observer
     * khong phat lai gia tri cu, nen phai tu dong bo mot lan.
     */
    protected final void followSessionStatus() {

        if (!isResumedNow()) {
            return;
        }

        StudySession session = controller().currentSession();
        if (session == null) {
            return;
        }

        int target = destinationForStatus(session.getStatus());
        if (target == 0) {
            return;
        }

        NavController nav = nav();
        if (nav.getCurrentDestination() == null
                || nav.getCurrentDestination().getId() == target) {
            return;
        }

        goTo(target);
    }

    @Override
    public void onResume() {
        super.onResume();

        // Thoat duoc yeu cau trong luc man hinh chua san sang (vd loi mang ve
        // dung luc nguoi dung bam Home): lam ngay bay gio.
        if (pendingExit) {
            pendingExit = false;
            performExitToHome();
            return;
        }

        // Man hinh vua sang lai (nguoi dung nhac may len): dong bo man hinh voi
        // trang thai server da doi trong luc man hinh tat.
        followSessionStatus();
    }

    /**
     * Bat/dung foreground service theo trang thai phien.
     *
     * <p>Service chi can song khi con phien dang mo: no giu cam bien va
     * heartbeat khi man hinh tat. Phien da ket thuc thi khong con gi de dem.
     */
    private void applyTrackingState(@NonNull StudySession session) {

        if (!isAdded()) {
            return;
        }

        if (session.isFinished()) {
            StudyTrackingService.stop(requireContext());
            StudyScreenBrightness.restore(requireActivity());
        } else {
            StudyTrackingService.start(requireContext());
            if (session.isCounting()) {
                // Neu proximity wake lock duoc ho tro, man hinh se tat han.
                // Neu OEM khong cho phep, fallback nay van tiet kiem pin bang
                // cach ha do sang cua rieng cua so StudyY.
                StudyScreenBrightness.dim(requireActivity());
            } else {
                StudyScreenBrightness.restore(requireActivity());
            }
        }
    }

    /** Fragment dang o foreground va duoc phep navigate. */
    protected boolean isResumedNow() {
        return isAdded()
                && getViewLifecycleOwner().getLifecycle().getCurrentState()
                        .isAtLeast(Lifecycle.State.RESUMED);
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
        NavRoutes.navigate(controller, destinationId, options);
    }

    /**
     * Thoat han khoi luong hoc ngoai app, ve trang chu.
     *
     * <p>Phai bo **ca** {@code studyout_nav} khoi back stack: neu chi navigate
     * toi {@code cl_home_root} thi Back tu trang chu se quay lai man hinh dang
     * hoc. {@link NavRoutes#exitTo} lo ca hai truong hop (trang chu con duoi
     * stack, hoac mo app thang vao luong nay).
     */
    protected void exitToHome() {

        // Khong navigate khi fragment chua RESUMED: activity co the da
        // onSaveInstanceState (nguoi dung vua bam Home), va NavController se
        // nem IllegalStateException. Doi den onResume.
        if (!isResumedNow()) {
            pendingExit = true;
            return;
        }

        performExitToHome();
    }

    private void performExitToHome() {
        if (!isAdded()) {
            return;
        }
        StudyTrackingService.stop(requireContext());
        StudyScreenBrightness.restore(requireActivity());
        // Quen phien da dong: neu con giu, lan sau vao luong nay man hinh se
        // nhay thang toi trang tong ket cu (xem {@code clearIfFinished}).
        controller().clearIfFinished();
        NavRoutes.exitTo(nav(), R.id.cl_home_root, R.id.studyout_nav);
    }

    /** Gan listener, bo qua neu view khong ton tai (layout co the thieu nut). */
    protected static void onClick(@Nullable View view, @NonNull Runnable action) {
        if (view != null) {
            view.setOnClickListener(v -> action.run());
        }
    }
}
