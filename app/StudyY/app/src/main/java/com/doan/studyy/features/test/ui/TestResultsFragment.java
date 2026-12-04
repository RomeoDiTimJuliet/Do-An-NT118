package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S04TestResultsFragmentBinding;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.viewmodel.TestResultsViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/** Màn "Kết quả": điểm, số câu đúng/sai, thời gian; xem lại câu sai/đánh dấu và làm lại đề. */
public final class TestResultsFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestResultsFragmentBinding binding;
    private TestResultsViewModel viewModel;

    private long testId;
    private long attemptId;

    public TestResultsFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestResultsFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestResultsViewModel.class);

        readArguments();

        // ================= Gọi các hàm setup ban đầu =================
        loadResultsBySource();
        displayScorePercentage();
        displayAnswerStats();
        displayDurationStats();
        setupNavigationActions();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        binding = null;
    }

    private void readArguments() {
        Bundle args = getArguments();
        testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;
        attemptId = args != null ? args.getLong(TestNavArgs.ARG_ATTEMPT_ID, 0L) : 0L;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Tải kết quả từ RoomDB và đồng bộ với server nếu có attemptId
    private void loadResultsBySource() {
        viewModel.loadTestResults(testId, attemptId);
    }

    // Observe phần trăm điểm số tổng và hiển thị lên giao diện
    private void displayScorePercentage() {
        viewModel.getScorePercentage().observe(getViewLifecycleOwner(), percentageStr -> {
            if (binding != null) {
                binding.tvTestScorePercentage.setText(percentageStr);
            }
        });
    }

    // Observe chuỗi hiển thị số câu đúng và sai cùng phần trăm
    private void displayAnswerStats() {
        viewModel.getCorrectStats().observe(getViewLifecycleOwner(), correctStr -> {
            if (binding != null) {
                binding.tvTestCorrectCountValue.setText(correctStr);
            }
        });

        viewModel.getIncorrectStats().observe(getViewLifecycleOwner(), incorrectStr -> {
            if (binding != null) {
                binding.tvTestIncorrectCountValue.setText(incorrectStr);
            }
        });
    }

    // Observe chuỗi hiển thị thời gian làm bài đã được chuẩn hóa
    private void displayDurationStats() {
        viewModel.getDurationStats().observe(getViewLifecycleOwner(), durationStr -> {
            if (binding != null) {
                binding.tvTestDurationValue.setText(durationStr);
            }
        });

        viewModel.getRetakeInProgress().observe(getViewLifecycleOwner(), inProgress -> {
            if (binding != null) {
                binding.btnTestRetakeTest.setEnabled(!Boolean.TRUE.equals(inProgress));
            }
        });

        viewModel.getRetakeAttemptEvent().observe(getViewLifecycleOwner(), newAttemptId -> {
            if (newAttemptId == null) {
                return;
            }
            viewModel.clearRetakeAttemptEvent();
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, newAttemptId);
            args.putBoolean(TestNavArgs.ARG_RETRY_WRONG, false);
            NavOptions options = new NavOptions.Builder()
                    .setPopUpTo(R.id.cl_test_results_root, true)
                    .build();
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root,
                    options,
                    args
            );
        });

        viewModel.getActionError().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                viewModel.clearActionError();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }


    // ==================== ĐIỀU HƯỚNG & HÀNH ĐỘNG (NAVIGATION & ACTIONS) ====================

    // Ghi đè cả 3 nút hành động để truyền đủ testId & attemptId qua Bundle
    private void setupNavigationActions() {
        binding.btnTestReviewWrong.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, attemptId);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_review_wrong_root,
                    null,
                    args
            );
        });

        binding.btnTestReviewBookmarked.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, attemptId);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_bookmarked_root,
                    null,
                    args
            );
        });

        binding.btnTestRetakeTest.setOnClickListener(v -> viewModel.retakeTest(testId));
    }
}
