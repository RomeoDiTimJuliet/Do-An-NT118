package com.doan.studyy.features.study.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.data.model.StudySessionStatus;
import com.doan.studyy.databinding.S08StudyoutStudyingFragmentBinding;
import com.doan.studyy.features.study.viewmodel.StudyingViewModel;

/**
 * Màn hình 3/5: đồng hồ đang chạy, phần trên điện thoại đang bị che.
 *
 * <p>Đồng hồ chỉ hiện số giây do server tính cộng phần trôi qua kể từ
 * {@code serverTime} — xem {@code StudySession#projectSecondsAt(long)}.
 *
 * <p>Người dùng nhấc máy lên thì server chốt giờ ({@code pick-up}) và app sang
 * màn hình tạm dừng. Camera nhấc máy do {@code StudyTrackingService} phát
 * hiện; màn hình này chỉ đổi khi server trả status {@code PAUSED}.
 */
public final class StudyingFragment extends StudyFragment {

    private S08StudyoutStudyingFragmentBinding binding;
    private StudyingViewModel viewModel;
    private boolean navigating;

    public StudyingFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutStudyingFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(StudyingViewModel.class);

        binding.btnStudyoutStudyingTimer.setText(DurationFormat.clock(0L));

        viewModel.getDisplaySeconds().observe(getViewLifecycleOwner(), seconds ->
                binding.btnStudyoutStudyingTimer.setText(
                        DurationFormat.clock(seconds == null ? 0L : seconds)));

        observeSession();

        // Back = nhấc máy lên: dừng đồng hồ trước khi rời màn hình, nếu không
        // server vẫn tính giờ trong khi người dùng đã thoát.
        onClick(binding.btnBack, this::pauseNow);

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        pauseNow();
                    }
                }
        );

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error == null) {
                return;
            }
            Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
            viewModel.clearError();
            // 401/404: phiên không còn tồn tại ở server, không thể đếm tiếp.
            if (error.getKind() == com.doan.studyy.core.network.ApiException.Kind.UNAUTHORIZED
                    || error.getKind() == com.doan.studyy.core.network.ApiException.Kind.NOT_FOUND) {
                exitToHome();
            }
        });
    }

    /** Nhấc máy lên theo ý người dùng (nút Back): server chốt giờ trước. */
    private void pauseNow() {
        if (navigating) {
            return;
        }
        navigating = true;
        viewModel.pickUp();
        // Không đợi server: đồng hồ dừng ngay, và màn hình tạm dừng sẽ được
        // mở khi response về ({@link #destinationForStatus}).
    }

    @Override
    protected int destinationForStatus(@NonNull StudySessionStatus status) {
        if (status == StudySessionStatus.PAUSED) {
            return R.id.cl_studyout_pause_root;
        }
        if (status == StudySessionStatus.COMPLETED
                || status == StudySessionStatus.CANCELLED) {
            return R.id.cl_studyout_summary_root;
        }
        return 0;
    }

    @Override
    public void onResume() {
        super.onResume();
        navigating = false;

        // Màn hình có thể được mở lại sau khi app bị kill: đọc lại số giây
        // server đã tính thay vì hiện 00:00:00. Hàm tự bỏ qua khi phiên đang
        // chạy hoặc đang tạo (tránh xóa mất phiên vừa tạo).
        if (viewModel != null) {
            viewModel.refreshActiveIfIdle();
        }
    }
}
