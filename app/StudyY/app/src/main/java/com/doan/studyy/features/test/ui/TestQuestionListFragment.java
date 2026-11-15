package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;

/**
 * Màn hình "Sơ đồ câu hỏi" (module 4).
 *
 * <p>Module luyện đề chưa có API nên đây là dữ liệu mẫu tĩnh: 30 câu, mỗi ô
 * mang một trạng thái cố định (chưa làm / đã làm / đánh dấu) để lưới trông
 * giống đề thật thay vì một khung trắng.
 *
 * <p>Phần còn thiếu so với bản thật: bấm vào một ô phải nhảy tới đúng câu đó
 * trong màn "Đang làm bài". Hiện chưa nối vì màn làm bài chưa giữ được vị trí
 * câu đang xem.
 */
public final class TestQuestionListFragment extends BaseScreenFragment {

    /** Số câu của đề mẫu. */
    private static final int SAMPLE_QUESTION_COUNT = 30;

    public TestQuestionListFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView grid = view.findViewById(R.id.rv_test_question_grid);

        if (grid == null) {
            return;
        }

        QuestionGridAdapter adapter = new QuestionGridAdapter(SAMPLE_QUESTION_COUNT);

        // Layout khai báo GridLayoutManager trong XML, nhưng adapter vẫn phải
        // được đặt thì RecyclerView mới vẽ được ô nào.
        if (!(grid.getLayoutManager() instanceof GridLayoutManager)) {
            grid.setLayoutManager(new GridLayoutManager(view.getContext(), 5));
        }

        grid.setAdapter(adapter);
    }
}