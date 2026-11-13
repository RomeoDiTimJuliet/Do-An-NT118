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
 * Man hinh 2/5: cho nguoi dung che phan tren dien thoai de bat dau.
 *
 * <p>Cam bien do {@code StudyTrackingService} giu — xem {@link StudyFragment}.
 * Man hinh nay chi: dam bao co phien {@code WAITING}, va roi sang man hinh
 * tuong ung khi server bao trang thai da doi.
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

        // Dam bao co phien WAITING: neu vao thang man hinh nay (back, hoac mo
        // lai app) thi van phai co phien de goi face-down.
        viewModel.prepare();

        observeSession();

        binding.btnStudyoutExit.setOnClickListener(v -> {
            viewModel.finish();
            exitToHome();
        });

        onClick(binding.btnStudyoutBack, this::exitToHome);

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
            // Da hoc duoc mot doan roi nhac may len: man hinh tam dung moi la
            // dung cho, khong phai man hinh "chuan bi".
            return R.id.cl_studyout_pause_root;
        }
        if (status == StudySessionStatus.COMPLETED
                || status == StudySessionStatus.CANCELLED) {
            return R.id.cl_studyout_summary_root;
        }
        // WAITING: o lai cho nguoi dung che cam bien.
        return 0;
    }
}
