package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.databinding.S04TestDetailsFragmentBinding;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.viewmodel.TestDetailsViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/** Màn chi tiết đề: hiện thông tin đề đã chọn, xuất bản nháp và mở lượt làm bài. */
public final class TestDetailsFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestDetailsFragmentBinding binding;
    private TestDetailsViewModel viewModel;

    private long testId;
    private boolean isOwner;
    @Nullable
    private String statusHint;

    public TestDetailsFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestDetailsFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestDetailsViewModel.class);

        readArguments();

        // ================= Gọi các hàm setup ban đầu =================
        displayTestDetails();
        setupStartTest();

        viewModel.loadTestDetails(testId, isOwner, statusHint);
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
        isOwner = args != null && args.getBoolean(TestNavArgs.ARG_IS_OWNER, false);
        statusHint = args != null ? args.getString(TestNavArgs.ARG_TEST_STATUS) : null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Hiển thị tiêu đề, mô tả chi tiết và trạng thái nút bắt đầu / xuất bản
    private void displayTestDetails() {
        viewModel.getTestDetails().observe(getViewLifecycleOwner(), details -> {
            if (details == null || binding == null) {
                return;
            }
            binding.tvTestTitle.setText(details.getTitle());
            String subject = details.getSubject() != null ? details.getSubject() : "";
            binding.tvTestDescription.setText(
                    details.getQuestionCount() + " câu · " +
                            details.getMinutes() + " phút" +
                            (subject.isEmpty() ? "" : " · " + subject)
            );
            boolean isDraft = TestSummaryRemote.DRAFT.equalsIgnoreCase(details.getStatus());
            binding.btnTestStart.setText(
                    isDraft ? R.string.tv_test_xuat_ban_bo_kiem_tra : R.string.tv_test_bat_dau_lam
            );
        });

        viewModel.getActionInProgress().observe(getViewLifecycleOwner(), inProgress -> {
            if (binding != null) {
                binding.btnTestStart.setEnabled(!Boolean.TRUE.equals(inProgress));
            }
        });

        viewModel.getPublishSuccess().observe(getViewLifecycleOwner(), published -> {
            if (Boolean.TRUE.equals(published)) {
                viewModel.clearPublishSuccess();
                Toast.makeText(requireContext(), "Xuất bản thành công", Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getStartAttemptEvent().observe(getViewLifecycleOwner(), attemptId -> {
            if (attemptId == null) {
                return;
            }
            viewModel.clearStartAttemptEvent();
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, attemptId);
            args.putBoolean(TestNavArgs.ARG_RETRY_WRONG, false);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root,
                    null,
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

    // Xuất bản bản nháp hoặc khởi tạo lượt làm bài mới rồi chuyển sang màn hình làm bài
    private void setupStartTest() {
        binding.btnTestStart.setOnClickListener(v -> {
            com.doan.studyy.features.test.data.model.TestDetails current =
                    viewModel.getTestDetails().getValue();
            String currentStatus = current != null ? current.getStatus() : statusHint;
            if (TestSummaryRemote.DRAFT.equalsIgnoreCase(currentStatus)) {
                viewModel.publishTest();
            } else {
                viewModel.startNewTestSession();
            }
        });
    }
}
