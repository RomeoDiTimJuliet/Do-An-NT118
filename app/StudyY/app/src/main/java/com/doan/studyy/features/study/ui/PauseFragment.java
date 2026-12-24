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
import com.doan.studyy.databinding.S08StudyoutPauseFragmentBinding;
import com.doan.studyy.features.study.viewmodel.PauseViewModel;

/**
 * Màn hình 4/5: người dùng vừa nhấc máy lên, đồng hồ đứng yên.
 *
 * <p>Che cảm biến lại thì tiếp tục tính giờ; bấm "Kết thúc học ngoài app" thì
 * chốt phiên và sang màn hình tổng kết.
 */
public final class PauseFragment extends StudyFragment {

    private S08StudyoutPauseFragmentBinding binding;
    private PauseViewModel viewModel;
    private boolean navigating;

    public PauseFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutPauseFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(PauseViewModel.class);

        binding.tvStudyoutPauseTimer.setText(DurationFormat.clock(0L));

        // Tạm dừng thì không tick: hiện đúng số giây server đã chốt.
        viewModel.getDisplaySeconds().observe(getViewLifecycleOwner(), seconds ->
                binding.tvStudyoutPauseTimer.setText(
                        DurationFormat.clock(seconds == null ? 0L : seconds)));

        observeSession();

        binding.btnStudyoutFinish.setOnClickListener(v -> {
            if (navigating) {
                return;
            }
            navigating = true;
            viewModel.finish();
            // Màn hình tổng kết sẽ mở khi server trả COMPLETED
            // ({@link #destinationForStatus}).
        });

        onClick(binding.btnBack, this::exitToHome);

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        // Back khi đang tạm dừng phải thoát hẳn luồng: quay về
                        // màn hình "đang học" sẽ hiện đồng hồ đứng yên, vô nghĩa.
                        exitToHome();
                    }
                }
        );

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }

    @Override
    protected int destinationForStatus(@NonNull StudySessionStatus status) {
        if (status.isCounting()) {
            // Che cảm biến lại: tiếp tục tính giờ.
            return R.id.cl_studyout_studying_root;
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
    }
}
