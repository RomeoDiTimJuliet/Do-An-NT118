package com.doan.studyy.features.test.ui;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S04TestBookmarkedFragmentBinding;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.ui.adapter.TestBookmarkAdapter;
import com.doan.studyy.features.test.viewmodel.TestBookmarkedViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/** Màn "Câu đánh dấu": liệt kê các câu đã đánh dấu, bấm để mở lại đúng câu đó. */
public final class TestBookmarkedFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestBookmarkedFragmentBinding binding;
    private TestBookmarkedViewModel viewModel;
    private TestBookmarkAdapter adapter;

    private long testId;
    private long attemptId;

    public TestBookmarkedFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestBookmarkedFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestBookmarkedViewModel.class);

        readArguments();

        // ================= Gọi các hàm setup ban đầu =================
        setupRecyclerView();
        displayBookmarkedCount();
        displayBookmarkedList();
        setupNavigation();

        viewModel.loadBookmarkedData(testId, attemptId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng adapter và view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        adapter = null;
        binding = null;
    }

    private void readArguments() {
        Bundle args = getArguments();
        testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;
        attemptId = args != null ? args.getLong(TestNavArgs.ARG_ATTEMPT_ID, 0L) : 0L;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Khởi tạo danh sách câu hỏi đã đánh dấu
    private void setupRecyclerView() {
        adapter = new TestBookmarkAdapter(item ->
                viewModel.selectBookmarkedQuestion(testId, attemptId, item.getIndex())
        );
        binding.rvTestBookmarkedList.setAdapter(adapter);

        viewModel.getOpenQuestionEvent().observe(getViewLifecycleOwner(), event -> {
            if (event == null) {
                return;
            }
            viewModel.clearOpenQuestionEvent();
            Bundle args = new Bundle();
            args.putLong(TestNavArgs.ARG_TEST_ID, testId);
            args.putLong(TestNavArgs.ARG_ATTEMPT_ID, event.attemptId);
            args.putInt(TestNavArgs.ARG_START_INDEX, event.index);
            args.putBoolean(TestNavArgs.ARG_READ_ONLY, event.readOnly);
            args.putBoolean(TestNavArgs.ARG_RETRY_WRONG, event.retryWrong);
            NavRoutes.navigate(
                    NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root,
                    null,
                    args
            );
        });
    }

    // Hiển thị tổng số lượng câu hỏi đã đánh dấu
    @SuppressLint("SetTextI18n")
    private void displayBookmarkedCount() {
        viewModel.getBookmarkedCount().observe(getViewLifecycleOwner(), count -> {
            if (binding != null && count != null) {
                binding.tvTestBookmarkedCount.setText("☆ " + count + " CÂU ĐÁNH DẤU");
            }
        });
    }

    // Hiển thị danh sách câu hỏi đã đánh dấu hoặc trạng thái rỗng
    private void displayBookmarkedList() {
        viewModel.getBookmarkedList().observe(getViewLifecycleOwner(), list -> {
            if (binding == null || adapter == null) {
                return;
            }
            adapter.submitList(list);
            if (list == null || list.isEmpty()) {
                binding.tvTestEmptyBookmarked.setVisibility(View.VISIBLE);
            } else {
                binding.tvTestEmptyBookmarked.setVisibility(View.GONE);
            }
        });
    }


    // ==================== ĐIỀU HƯỚNG (NAVIGATION) ====================

    // Xử lý điều hướng quay lại màn hình kết quả
    private void setupNavigation() {
        binding.btnTestReviewBack.setOnClickListener(v -> {
            NavController navController = NavHostFragment.findNavController(this);
            NavBackStackEntry prev = navController.getPreviousBackStackEntry();
            if (prev != null && prev.getDestination().getId() == R.id.cl_test_results_root) {
                navController.popBackStack();
            } else {
                Bundle args = new Bundle();
                args.putLong(TestNavArgs.ARG_TEST_ID, testId);
                args.putLong(TestNavArgs.ARG_ATTEMPT_ID, attemptId);
                NavRoutes.navigate(
                        navController,
                        R.id.cl_test_results_root,
                        null,
                        args
                );
            }
        });
    }
}
