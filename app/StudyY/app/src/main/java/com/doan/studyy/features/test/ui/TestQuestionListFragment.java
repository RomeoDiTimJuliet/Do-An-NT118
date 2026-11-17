package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.features.test.data.TestSession;

/** Màn "Sơ đồ câu hỏi": tổng quan trạng thái từng câu, bấm để nhảy tới câu đó. */
public final class TestQuestionListFragment extends BaseScreenFragment {

    public TestQuestionListFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TestSession session = TestSession.current();
        int flagged = session.flaggedCount();
        int answered = session.answeredCount();

        text(view, R.id.tv_test_progress,
                "Tiến độ: " + answered + " / " + session.size());
        text(view, R.id.tv_test_finish, "Đã làm: " + answered);
        text(view, R.id.tv_test_unfinished, "Chưa làm: " + (session.size() - answered));
        text(view, R.id.tv_test_mark, "Đánh dấu: " + flagged);

        // Câu nào đã nộp bài thì Back về màn làm bài vẫn xem được, nên quay lại
        // bằng popBackStack thay vì mở thêm một màn làm bài nữa.
        View.OnClickListener back = v ->
                NavHostFragment.findNavController(this).popBackStack();
        View backBtn = view.findViewById(R.id.btn_test_back_to_test);
        if (backBtn != null) {
            backBtn.setOnClickListener(back);
        }

        RecyclerView grid = view.findViewById(R.id.rv_test_question_grid);
        if (grid == null) {
            return;
        }
        if (!(grid.getLayoutManager() instanceof GridLayoutManager)) {
            grid.setLayoutManager(new GridLayoutManager(view.getContext(), 5));
        }
        grid.setAdapter(new QuestionGridAdapter(session, index -> {
            session.setIndex(index);
            NavHostFragment.findNavController(this).popBackStack();
        }));
    }

    private static void text(@NonNull View root, int id, @NonNull String value) {
        View v = root.findViewById(id);
        if (v instanceof TextView) {
            ((TextView) v).setText(value);
        }
    }
}
