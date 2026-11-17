package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.features.test.data.TestSampleData;
import com.doan.studyy.features.test.data.TestSampleData.Exam;
import com.doan.studyy.features.test.data.TestSession;

/** Màn chi tiết đề: hiện thông tin đề đã chọn và mở một lượt làm bài mới. */
public final class TestDetailsFragment extends BaseScreenFragment {

    public TestDetailsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Exam exam = TestSampleData.selected();
        ((TextView) view.findViewById(R.id.tv_test_title)).setText(exam.title);
        ((TextView) view.findViewById(R.id.tv_test_description)).setText(
                exam.questionCount + " câu · " + exam.minutes + " phút · " + exam.subject);

        view.findViewById(R.id.btn_test_start).setOnClickListener(v -> {
            TestSession.start(exam);
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root);
        });
    }
}
