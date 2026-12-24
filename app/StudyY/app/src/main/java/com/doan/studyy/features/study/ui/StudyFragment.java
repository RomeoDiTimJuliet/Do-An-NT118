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
 * Lớp cha của 5 màn hình học ngoài app.
 *
 * <p>Chung một {@link StudySessionController} để phiên học, đồng hồ đếm và
 * heartbeat không bị mất khi chuyển màn hình. Cung cấp hai thao tác điều hướng
 * mà luồng này cần: tới màn hình tiếp theo (không cho back về màn hình đã qua)
 * và thoát hẳn về trang chủ.
 *
 * <h3>Ai giữ cảm biến</h3>
 * <p>**Không** fragment nào đăng ký cảm biến nữa. Việc đó thuộc về
 * {@link StudyTrackingService} (foreground service sống cả khi màn hình tắt) —
 * xem javadoc ở đó. Các fragment chỉ **quan sát trạng thái phiên** để biết nên
 * hiện màn hình nào.
 *
 * <p>Lý do: cơ chế tính giờ là "che phần trên điện thoại giống lúc gọi điện",
 * nên hệ điều hành sẽ tắt màn hình. Màn hình tắt kéo theo {@code onPause} của
 * fragment; nếu cảm biến nằm trong fragment thì bị hủy đúng lúc cần nhất.
 *
 * <h3>Điều hướng theo trạng thái</h3>
 * <p>Server là nguồn sự thật: app không tự đổi màn hình khi cảm biến báo, mà
 * đợi khi **server trả status tương ứng**. Nhờ vậy khi màn hình tắt (không
 * navigate được) trạng thái vẫn đúng, và khi màn hình sáng lại thì app nhảy
 * thẳng tới màn hình khớp với thực tế — kể cả khi người dùng đã học 30 phút
 * trong lúc màn hình tắt.
 *
 * <p>Không navigate khi fragment chưa {@code RESUMED}: lúc màn hình tắt,
 * activity đã {@code onSaveInstanceState} và navigate sẽ ném
 * {@code IllegalStateException}. {@link #onResume()} lo phần đồng bộ lại.
 */
public abstract class StudyFragment extends BaseScreenFragment {

    /** Đã yêu cầu thoát nhưng fragment chưa RESUMED. */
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
     * Bắt đầu quan sát phiên: giữ foreground service đúng trạng thái và điều
     * hướng tới màn hình khớp với status server.
     *
     * <p>Gọi một lần trong {@code onViewCreated}.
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
     * Màn hình tương ứng với status, hoặc {@code 0} nếu fragment này không tự
     * chuyển đi đâu (màn hình đầu và màn hình tổng kết).
     */
    @IdRes
    protected int destinationForStatus(@NonNull StudySessionStatus status) {
        return 0;
    }

    /**
     * Chuyển tới màn hình khớp với status hiện tại (nếu khác màn hình đang mở).
     *
     * <p>Gọi trong {@code onResume}: sau khi màn hình tắt rồi sáng lại, observer
     * không phát lại giá trị cũ, nên phải tự đồng bộ một lần.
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

        // Thoát được yêu cầu trong lúc màn hình chưa sẵn sàng (vd lỗi mạng về
        // đúng lúc người dùng bấm Home): làm ngay bây giờ.
        if (pendingExit) {
            pendingExit = false;
            performExitToHome();
            return;
        }

        // Màn hình vừa sáng lại (người dùng nhấc máy lên): đồng bộ màn hình với
        // trạng thái server đã đổi trong lúc màn hình tắt.
        followSessionStatus();
    }

    /**
     * Bật/dừng foreground service theo trạng thái phiên.
     *
     * <p>Service chỉ cần sống khi còn phiên đang mở: nó giữ cảm biến và
     * heartbeat khi màn hình tắt. Phiên đã kết thúc thì không còn gì để đếm.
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
                // Nếu proximity wake lock được hỗ trợ, màn hình sẽ tắt hẳn.
                // Nếu OEM không cho phép, fallback này vẫn tiết kiệm pin bằng
                // cách hạ độ sáng của riêng cửa sổ StudyY.
                StudyScreenBrightness.dim(requireActivity());
            } else {
                StudyScreenBrightness.restore(requireActivity());
            }
        }
    }

    /** Fragment đang ở foreground và được phép navigate. */
    protected boolean isResumedNow() {
        return isAdded()
                && getViewLifecycleOwner().getLifecycle().getCurrentState()
                        .isAtLeast(Lifecycle.State.RESUMED);
    }

    /**
     * Đi tới màn hình tiếp theo và **bỏ màn hình hiện tại** khỏi back stack.
     *
     * <p>Nếu không pop, người dùng bấm Back ở màn "đang học" sẽ quay về màn
     * "chờ úp máy" và luồng bị rơi vào trạng thái không rõ ràng.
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
     * Thoát hẳn khỏi luồng học ngoài app, về trang chủ.
     *
     * <p>Phải bỏ **cả** {@code studyout_nav} khỏi back stack: nếu chỉ navigate
     * tới {@code cl_home_root} thì Back từ trang chủ sẽ quay lại màn hình đang
     * học. {@link NavRoutes#exitTo} lo cả hai trường hợp (trang chủ còn dưới
     * stack, hoặc mở app thẳng vào luồng này).
     */
    protected void exitToHome() {

        // Không navigate khi fragment chưa RESUMED: activity có thể đã
        // onSaveInstanceState (người dùng vừa bấm Home), và NavController sẽ
        // ném IllegalStateException. Đợi đến onResume.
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
        // Quên phiên đã đóng: nếu còn giữ, lần sau vào luồng này màn hình sẽ
        // nhảy thẳng tới trang tổng kết cũ (xem {@code clearIfFinished}).
        controller().clearIfFinished();
        NavRoutes.exitTo(nav(), R.id.cl_home_root, R.id.studyout_nav);
    }

    /** Gắn listener, bỏ qua nếu view không tồn tại (layout có thể thiếu nút). */
    protected static void onClick(@Nullable View view, @NonNull Runnable action) {
        if (view != null) {
            view.setOnClickListener(v -> action.run());
        }
    }
}
