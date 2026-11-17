package com.doan.studyy.features.test.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.features.test.data.TestSampleData.Question;
import com.doan.studyy.features.test.data.TestSession;

import java.util.ArrayList;
import java.util.List;

/** Màn "Xem lại câu sai": đáp án bạn chọn, đáp án đúng, và nút làm lại các câu sai. */
public final class TestReviewWrongFragment extends BaseScreenFragment {

    public TestReviewWrongFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TestSession session = TestSession.current();
        List<Integer> wrong = session.wrongIndexes();

        ((TextView) view.findViewById(R.id.tv_test_review_count))
                .setText(wrong.size() + " CÂU CẦN ÔN LẠI");

        View empty = view.findViewById(R.id.tv_test_empty_wrong);
        RecyclerView list = view.findViewById(R.id.rv_test_wrong_list);
        View retry = view.findViewById(R.id.btn_test_retry_wrong);

        empty.setVisibility(wrong.isEmpty() ? View.VISIBLE : View.GONE);
        retry.setVisibility(wrong.isEmpty() ? View.GONE : View.VISIBLE);
        list.setAdapter(new Adapter(session, wrong));

        retry.setOnClickListener(v -> {
            List<Question> questions = new ArrayList<>();
            for (int i : wrong) {
                questions.add(session.question(i));
            }
            TestSession.startRetry(session.exam(), questions);
            NavRoutes.navigate(NavHostFragment.findNavController(this),
                    R.id.cl_test_taking_root);
        });
    }

    private static final class Adapter extends RecyclerView.Adapter<Adapter.Holder> {

        private final TestSession session;
        private final List<Integer> indexes;

        Adapter(TestSession session, List<Integer> indexes) {
            this.session = session;
            this.indexes = indexes;
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View item = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.s04_test_wrong_item, parent, false);
            return new Holder(item);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            int i = indexes.get(position);
            Question q = session.question(i);
            int picked = session.answer(i);

            h.title.setText("Câu " + (i + 1) + ": " + q.text);
            String yours = picked < 0 ? "Bạn chưa trả lời" : "Bạn chọn: " + q.options[picked];
            h.details.setText(yours + "\nĐáp án đúng: " + q.options[q.correct]);
        }

        @Override
        public int getItemCount() {
            return indexes.size();
        }

        static final class Holder extends RecyclerView.ViewHolder {
            final TextView title;
            final TextView details;

            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.tv_test_wrong_item_title);
                details = itemView.findViewById(R.id.tv_test_wrong_item_details);
            }
        }
    }
}
