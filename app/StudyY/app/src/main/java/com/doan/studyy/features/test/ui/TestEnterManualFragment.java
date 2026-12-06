package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S04TestEnterManualFragmentBinding;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.ui.adapter.TestEnterManualAdapter;
import com.doan.studyy.features.test.viewmodel.TestEnterManualViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

/**
 * Màn hình "Nhập câu hỏi thủ công".
 */
public final class TestEnterManualFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestEnterManualFragmentBinding binding;
    private TestEnterManualViewModel viewModel;
    private TestEnterManualAdapter adapter;
    private long testId = 0L;

    public TestEnterManualFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestEnterManualFragmentBinding.bind(view);

        Bundle args = getArguments();
        testId = args != null ? args.getLong(TestNavArgs.ARG_TEST_ID, 0L) : 0L;

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestEnterManualViewModel.class);

        // ================= Gọi các hàm setup ban đầu =================
        setupRecyclerView();
        observeSubmissionResult();
        setupAddQuestion();
        setupSaveQuestions();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng adapter và view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        adapter = null;
        binding = null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Khởi tạo danh sách nhập câu hỏi thủ công
    private void setupRecyclerView() {
        adapter = new TestEnterManualAdapter();
        binding.rvTestQuestionsContainer.setAdapter(adapter);
    }

    // Lắng nghe kết quả lưu danh sách câu hỏi nháp và quay lại màn hình trước
    private void observeSubmissionResult() {
        viewModel.getIsSubmissionSuccessful().observe(getViewLifecycleOwner(), success -> {
            if (Boolean.TRUE.equals(success)) {
                viewModel.resetSubmissionFlag();
                Toast.makeText(requireContext(), "Đã lưu bản nháp câu hỏi", Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).popBackStack();
            }
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(), isLoading -> updateSaveButtonEnabled());
        viewModel.getSavingState().observe(getViewLifecycleOwner(), isSaving -> updateSaveButtonEnabled());

        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_SHORT).show();
                viewModel.clearError();
            }
        });
    }

    private void updateSaveButtonEnabled() {
        if (binding == null) {
            return;
        }
        boolean busy = Boolean.TRUE.equals(viewModel.getLoading().getValue())
                || Boolean.TRUE.equals(viewModel.getSavingState().getValue());
        binding.btnTestLuu.setEnabled(!busy);
    }


    // ==================== TƯƠNG TÁC NGƯỜI DÙNG (USER INTERACTION) ====================

    // Thêm một ô nhập câu hỏi mới và cuộn xuống cuối danh sách
    private void setupAddQuestion() {
        binding.btnTestAddQuestion.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.addQuestion();
                binding.rvTestQuestionsContainer.smoothScrollToPosition(adapter.getItemCount() - 1);
            }
        });
    }


    // ==================== LƯU & ĐIỀU HƯỚNG (SAVE & NAVIGATION) ====================

    // Kiểm tra hợp lệ và lưu danh sách câu hỏi ở trạng thái DRAFT
    private void setupSaveQuestions() {
        binding.btnTestLuu.setOnClickListener(v -> {
            if (adapter != null && adapter.isValid()) {
                viewModel.submitQuestions(testId, adapter.getQuestions());
            } else {
                Toast.makeText(requireContext(), "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
