package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S04TestQuestionListFragmentBinding;
import com.doan.studyy.features.test.ui.adapter.QuestionGridAdapter;
import com.doan.studyy.features.test.viewmodel.TestQuestionListViewModel;
import com.doan.studyy.features.test.viewmodel.TestViewModel;

import java.util.ArrayList;

/** Màn "Sơ đồ câu hỏi": tổng quan trạng thái từng câu, bấm để nhảy tới câu đó. */
public final class TestQuestionListFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S04TestQuestionListFragmentBinding binding;
    private TestQuestionListViewModel viewModel;
    private QuestionGridAdapter adapter;

    public TestQuestionListFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S04TestQuestionListFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new TestViewModel.Factory(requireActivity().getApplication())
        ).get(TestQuestionListViewModel.class);

        // ================= Gọi các hàm setup ban đầu =================
        setupRecyclerView();
        receiveBundleData();
        displayQuestionStats();
        displayQuestionGrid();
        setupNavigation();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng adapter và view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        adapter = null;
        binding = null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Nhận bundle từ màn hình làm bài với 3 key: "finished", "bookmark", "not finished"
    private void receiveBundleData() {
        Bundle args = getArguments();
        ArrayList<Integer> finished = args != null ? args.getIntegerArrayList("finished") : new ArrayList<>();
        ArrayList<Integer> bookmark = args != null ? args.getIntegerArrayList("bookmark") : new ArrayList<>();
        ArrayList<Integer> notFinished = args != null ? args.getIntegerArrayList("not finished") : new ArrayList<>();
        viewModel.loadFromBundle(finished, bookmark, notFinished);
    }

    // Khởi tạo lưới danh sách câu hỏi
    private void setupRecyclerView() {
        adapter = new QuestionGridAdapter(index ->
                NavHostFragment.findNavController(this).popBackStack()
        );
        binding.rvTestQuestionGrid.setAdapter(adapter);
    }

    // Hiển thị các thông số tiến độ, đã làm, chưa làm và đánh dấu
    private void displayQuestionStats() {
        viewModel.getProgressText().observe(getViewLifecycleOwner(), text -> {
            binding.tvTestProgress.setText(text);
        });

        viewModel.getFinishText().observe(getViewLifecycleOwner(), text -> {
            binding.tvTestFinish.setText(text);
        });

        viewModel.getUnfinishedText().observe(getViewLifecycleOwner(), text -> {
            binding.tvTestUnfinished.setText(text);
        });

        viewModel.getMarkText().observe(getViewLifecycleOwner(), text -> {
            binding.tvTestMark.setText(text);
        });
    }

    // Hiển thị danh sách trạng thái từng câu hỏi lên RecyclerView
    private void displayQuestionGrid() {
        viewModel.getQuestionItems().observe(getViewLifecycleOwner(), items -> {
            adapter.submitList(items);
        });
    }


    // ==================== ĐIỀU HƯỚNG (NAVIGATION) ====================

    // Câu nào đã nộp bài thì Back về màn làm bài vẫn xem được, nên quay lại
    // bằng popBackStack thay vì mở thêm một màn làm bài nữa.
    private void setupNavigation() {
        binding.btnTestBackToTest.setOnClickListener(v ->
                NavHostFragment.findNavController(this).popBackStack()
        );
    }
}
