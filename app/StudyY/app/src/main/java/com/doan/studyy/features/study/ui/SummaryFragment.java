package com.doan.studyy.features.study.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.databinding.S08StudyoutSummaryFragmentBinding;
import com.doan.studyy.features.study.tracking.StudyTrackingService;
import com.doan.studyy.features.study.viewmodel.SummaryViewModel;

/**
 * Màn hình 5/5: tổng kết phiên học ngoài app.
 *
 * <p>Chỉ hiện số giây server đã chốt ({@code totalActiveSeconds}); phiên đã
 * kết thúc nên không tick thêm.
 *
 * <p>Màn hình này chỉ ghi nhận thời gian **học ngoài app**. Phần "Trong ứng
 * dụng" thuộc module khác (Flashcard / Luyện đề), nên ở đây hiện "Chưa có dữ
 * liệu" thay vì 00:00:00 — số 0 sẽ bị hiểu là "không học gì trong app".
 */
public final class SummaryFragment extends StudyFragment {

    private S08StudyoutSummaryFragmentBinding binding;
    private SummaryViewModel viewModel;

    public SummaryFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S08StudyoutSummaryFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);

        // Đã kết thúc: không còn gì để tick hay heartbeat, và không được để
        // service tiếp tục giữ cảm biến + wakelock.
        viewModel.settleAfterFinish();
        StudyTrackingService.stop(requireContext());

        binding.tvStudyoutTotalTimeValue.setText(DurationFormat.summaryDuration(0L));
        binding.tvStudyoutOutsideDuration.setText(DurationFormat.summaryDuration(0L));
        binding.tvStudyoutInAppDuration.setText(R.string.tv_studyout_summary_no_data);

        viewModel.getSession().observe(getViewLifecycleOwner(), session -> {
            if (session == null) {
                return;
            }
            long total = session.getTotalActiveSeconds();
            binding.tvStudyoutTotalTimeValue.setText(DurationFormat.summaryDuration(total));
            binding.tvStudyoutOutsideDuration.setText(DurationFormat.summaryDuration(total));
        });

        View.OnClickListener finishToHome = v -> exitToHome();
        binding.btnStudyoutComplete.setOnClickListener(finishToHome);
        onClick(binding.btnBack, this::exitToHome);

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }
}
