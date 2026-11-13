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
 * Man hinh 4/5: nguoi dung vua nhac may len, dong ho dung yen.
 *
 * <p>Che cam bien lai thi tiep tuc tinh gio; bam "Kết thúc học ngoài app" thi
 * chot phien va sang man hinh tong ket.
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

        // Tam dung thi khong tick: hien dung so giay server da chot.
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
            // Man hinh tong ket se mo khi server tra COMPLETED
            // ({@link #destinationForStatus}).
        });

        onClick(binding.btnStudyoutBack, this::exitToHome);

        requireActivity().getOnBackPressedDispatcher().addCallback(
                getViewLifecycleOwner(),
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        // Back khi dang tam dung phai thoat han luong: quay ve
                        // man hinh "dang hoc" se hien dong ho dung yen, vo nghia.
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
            // Che cam bien lai: tiep tuc tinh gio.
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
