package com.doan.studyy.features.study.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.data.model.StudySessionStatus;
import com.doan.studyy.databinding.S08StudyoutWaitFragmentBinding;
import com.doan.studyy.features.study.sensor.StudySensorCoordinator;
import com.doan.studyy.features.study.viewmodel.WaitViewModel;

/**
 * Màn hình 2/5: chờ người dùng che phần trên điện thoại để bắt đầu.
 *
 * <p>Cảm biến do {@code StudyTrackingService} giữ — xem {@link StudyFragment}.
 * Màn hình này chỉ: đảm bảo có phiên {@code WAITING}, và rồi sang màn hình
 * tương ứng khi server báo trạng thái đã đổi.
 */
public final class WaitFragment extends StudyFragment {

    private S08StudyoutWaitFragmentBinding binding;
    private WaitViewModel viewModel;

    public WaitFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutWaitFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(WaitViewModel.class);

        // Đảm bảo có phiên WAITING: nếu vào thẳng màn hình này (back, hoặc mở
        // lại app) thì vẫn phải có phiên để gọi face-down.
        viewModel.prepare();

        observeSession();

        binding.btnStudyoutExit.setOnClickListener(v -> {
            viewModel.finish();
            exitToHome();
        });

        onClick(binding.btnBack, this::exitToHome);

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        if (!StudySensorCoordinator.hasCoverSensor(requireContext())) {
            Toast.makeText(
                    requireContext(),
                    R.string.tv_studyout_sensor_unavailable,
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected int destinationForStatus(@NonNull StudySessionStatus status) {
        if (status.isCounting()) {
            return R.id.cl_studyout_studying_root;
        }
        if (status == StudySessionStatus.PAUSED) {
            // Đã học được một đoạn rồi nhấc máy lên: màn hình tạm dừng mới là
            // đúng chỗ, không phải màn hình "chuẩn bị".
            return R.id.cl_studyout_pause_root;
        }
        if (status == StudySessionStatus.COMPLETED
                || status == StudySessionStatus.CANCELLED) {
            return R.id.cl_studyout_summary_root;
        }
        // WAITING: ở lại chờ người dùng che cảm biến.
        return 0;
    }
}
