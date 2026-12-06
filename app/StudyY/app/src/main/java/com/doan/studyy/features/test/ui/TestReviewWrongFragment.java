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
import com.doan.studyy.databinding.S04TestReviewWrongFragmentBinding;
import com.doan.studyy.features.test.data.model.ReviewWrong;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.ui.adapter.ReviewWrongAdapter;
import com.doan.studyy.features.test.viewmodel.TestReviewWrongViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

import java.util.ArrayList;
import java.util.List;

/** Màn "Xem lại câu sai": đáp án bạn chọn, đáp án đúng, và nút làm lại các câu sai. */
public final class TestReviewWrongFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestReviewWrongFragmentBinding binding;
    private TestReviewWrongViewModel viewModel;

    private long testId;
    private long attemptId;

    public TestReviewWrongFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestReviewWrongFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestReviewWrongViewModel.class);

        readArguments();

        // ================= Gọi các hàm setup ban đầu =================
        displayWrongQuestions();
        setupRetryWrong();

        viewModel.loadWrongQuestions(testId, attemptId);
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

    // Hiển thị danh sách câu sai và trạng thái nút làm lại câu sai
    private void displayWrongQuestions() {
        viewModel.getWrongQuestions().observe(getViewLifecycleOwner(), wrongList -> {
            if (binding == null) {
                return;
            }
            List<ReviewWrong> items = wrongList != null ? wrongList : new ArrayList<>();
            binding.tvTestReviewCount.setText(items.size() + " CÂU CẦN ÔN LẠI");
            binding.tvTestEmptyWrong.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
            binding.btnTestRetryWrong.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
            binding.rvTestWrongList.setAdapter(new ReviewWrongAdapter(items));
        });

        viewModel.getRetryReadyEvent().observe(getViewLifecycleOwner(), ready -> {
            if (!Boolean.TRUE.equals(ready)) {
                return;
            }
            viewModel.clearRetryReadyEvent();
            if (binding != null) {
                binding.btnTestRetryWrong.setEnabled(true);
            }
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, 0L);
            args.putBoolean(TestNavArgs.ARG_RETRY_WRONG, true);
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
                if (binding != null) {
                    binding.btnTestRetryWrong.setEnabled(true);
                }
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }


    // ==================== ĐIỀU HƯỚNG & HÀNH ĐỘNG (NAVIGATION & ACTIONS) ====================

    // Chuẩn bị lượt làm lại các câu sai cục bộ và chuyển sang màn hình làm bài
    private void setupRetryWrong() {
        binding.btnTestRetryWrong.setOnClickListener(v -> {
            v.setEnabled(false);
            viewModel.prepareRetryWrongQuestions(testId);
        });
    }
}
