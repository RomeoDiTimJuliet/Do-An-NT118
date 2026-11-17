package com.doan.studyy.features.test.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.features.test.data.TestSampleData;
import com.doan.studyy.features.test.data.TestSampleData.Exam;

import java.util.List;
import java.util.Locale;

/**
 * Dùng chung cho ba tab Khám phá / Bài của tôi / Đã làm. Cả ba màn cùng inflate
 * {@code s04_test_base_fragment}, trong đó có đủ ba trang tab; mỗi màn chỉ hiện
 * trang của mình và đổ danh sách đề vào đó.
 */
final class TestListBinder {

    static final int EXPLORE = 0;
    static final int MINE = 1;
    static final int COMPLETED = 2;

    private static final int[] TAB_IDS = {
            R.id.tv_test_explore_2, R.id.btn_test_my_tests_2, R.id.btn_test_completed_4};
    private static final int[] EMPTY_IDS = {
            R.id.tv_test_empty_tests_message, R.id.tv_test_empty, R.id.tv_test_empty_completed_tests};

    private TestListBinder() {
    }

    static void bind(@NonNull Fragment fragment, @NonNull View view, int tab,
                     @NonNull List<Exam> source) {
        ViewGroup content = view.findViewById(R.id.fl_test_content);
        if (content == null || content.getChildCount() <= tab) {
            return;
        }

        for (int i = 0; i < content.getChildCount(); i++) {
            content.getChildAt(i).setVisibility(i == tab ? View.VISIBLE : View.GONE);
        }
        styleTabs(view, tab);

        View page = content.getChildAt(tab);
        LinearLayout list = page.findViewById(R.id.ll_test_list);
        View empty = page.findViewById(EMPTY_IDS[tab]);
        if (list == null) {
            return;
        }

        Runnable render = () -> {
            EditText search = view.findViewById(R.id.et_test_test_search_2);
            String query = search == null ? "" : search.getText().toString();
            fill(fragment, list, empty, source, query, tab);
        };
        render.run();

        EditText search = view.findViewById(R.id.et_test_test_search_2);
        if (search != null) {
            search.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    render.run();
                }
            });
        }
    }

    private static void styleTabs(@NonNull View view, int selected) {
        for (int i = 0; i < TAB_IDS.length; i++) {
            View tab = view.findViewById(TAB_IDS[i]);
            if (!(tab instanceof TextView)) {
                continue;
            }
            boolean on = i == selected;
            tab.setBackgroundResource(on
                    ? R.drawable.bg_rectangle_13radius_blue_light
                    : R.drawable.bg_rectangle_13radius_white);
            ((TextView) tab).setTextColor(ContextCompat.getColor(view.getContext(),
                    on ? R.color.study_blue : R.color.study_muted));
        }
    }

    private static void fill(@NonNull Fragment fragment, @NonNull LinearLayout list,
                             View empty, @NonNull List<Exam> source, @NonNull String query,
                             int tab) {
        list.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        LayoutInflater inflater = LayoutInflater.from(list.getContext());
        int gap = (int) (8 * list.getResources().getDisplayMetrics().density);
        int shown = 0;

        for (Exam exam : source) {
            if (!q.isEmpty()
                    && !exam.title.toLowerCase(Locale.ROOT).contains(q)
                    && !exam.subject.toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            View item = inflater.inflate(R.layout.s04_test_box_item, list, false);
            ((TextView) item.findViewById(R.id.tv_test_item)).setText(exam.title);
            ((TextView) item.findViewById(R.id.tv_test_item_2)).setText(subtitle(exam, tab));

            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) item.getLayoutParams();
            lp.bottomMargin = gap;
            item.setLayoutParams(lp);

            item.setOnClickListener(v -> {
                TestSampleData.select(exam.id);
                NavRoutes.navigate(NavHostFragment.findNavController(fragment),
                        R.id.cl_test_details_root);
            });
            View share = item.findViewById(R.id.btn_test_share);
            if (share != null) {
                share.setOnClickListener(v -> Toast.makeText(v.getContext(),
                        "Đã sao chép mã đề: " + exam.subject + "-" + exam.id,
                        Toast.LENGTH_SHORT).show());
            }
            list.addView(item);
            shown++;
        }

        if (empty != null) {
            empty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
        }
    }

    @NonNull
    static String subtitle(@NonNull Exam exam, int tab) {
        String base = exam.questionCount + " câu · " + exam.minutes + " phút · " + exam.subject;
        if (tab == COMPLETED && exam.score >= 0) {
            return "Điểm gần nhất " + exam.score + "% · " + exam.questionCount + " câu";
        }
        return base;
    }
}
