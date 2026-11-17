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
import com.doan.studyy.features.test.data.TestSession;

import java.util.Locale;

/** Màn "Kết quả": điểm, số câu đúng/sai, thời gian; lưu điểm vào tab "Đã làm". */
public final class TestResultsFragment extends BaseScreenFragment {

    public TestResultsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TestSession session = TestSession.current();
        session.finish(System.currentTimeMillis());
        // Lượt làm lại câu sai chỉ có vài câu, không được ghi đè điểm của cả đề.
        if (!session.isRetry()) {
            TestSampleData.recordScore(session.exam().id, session.percent());
        }

        int total = session.size();
        int correct = session.correctCount();
        long sec = session.durationSeconds();

        text(view, R.id.tv_test_score_percentage, session.percent() + "%");
        text(view, R.id.tv_test_correct_count_value,
                correct + " / " + total + " câu · " + session.percent() + "%");
        text(view, R.id.tv_test_incorrect_count_value,
                (total - correct) + " / " + total + " câu");
        text(view, R.id.tv_test_duration_value,
                String.format(Locale.ROOT, "%d phút %02d giây", sec / 60, sec % 60));

        view.findViewById(R.id.btn_test_retake_test).setOnClickListener(v -> {
            TestSession.start(session.exam());
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root);
        });
    }

    private static void text(@NonNull View root, int id, @NonNull String value) {
        View v = root.findViewById(id);
        if (v instanceof TextView) {
            ((TextView) v).setText(value);
        }
    }
}
