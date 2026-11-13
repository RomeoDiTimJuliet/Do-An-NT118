package com.doan.studyy.features.test.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lưới số thứ tự câu hỏi ở màn "Sơ đồ câu hỏi".
 *
 * <p>Vì sao cần lớp này: layout có {@code RecyclerView} với
 * {@code tools:listitem} — đó chỉ là gợi ý cho trình dựng giao diện, lúc chạy
 * RecyclerView không có adapter thì hiển thị **trống trơn**. Màn hình trông như
 * bị lỗi tải dữ liệu.
 *
 * <p>Dữ liệu là mẫu tĩnh: module luyện đề chưa có API, nên trạng thái từng câu
 * được sinh giả lập nhưng **ổn định theo số câu** để bấm qua lại không thấy
 * màu nhảy loạn.
 */
final class QuestionGridAdapter extends RecyclerView.Adapter<QuestionGridAdapter.Holder> {

    /** Trạng thái của một ô số câu. */
    enum State {
        /** Chưa làm. */
        UNANSWERED,
        /** Đã chọn đáp án. */
        ANSWERED,
        /** Đã đánh dấu để xem lại. */
        FLAGGED
    }

    private final List<Integer> numbers = new ArrayList<>();
    private final List<State> states = new ArrayList<>();

    QuestionGridAdapter(int count) {
        for (int i = 1; i <= count; i++) {
            numbers.add(i);
            states.add(fakeStateFor(i));
        }
    }

    /**
     * Trạng thái giả lập nhưng tất định.
     *
     * <p>Cứ 5 câu đánh dấu 1 câu, cứ 3 câu (trừ câu đã đánh dấu) coi như đã làm.
     * Dùng công thức thay vì {@code Random} để mở lại màn hình vẫn thấy đúng như
     * cũ — nhảy màu ngẫu nhiên mỗi lần mở trông như app lỗi.
     */
    @NonNull
    private static State fakeStateFor(int number) {
        if (number % 5 == 0) {
            return State.FLAGGED;
        }
        if (number % 3 == 0) {
            return State.ANSWERED;
        }
        return State.UNANSWERED;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.s04_test_small_box_fragment, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(numbers.get(position), states.get(position));
    }

    @Override
    public int getItemCount() {
        return numbers.size();
    }

    /** Danh sách số câu đã đánh dấu, để màn hình hiện phần chú thích. */
    @NonNull
    List<Integer> flaggedNumbers() {
        List<Integer> flagged = new ArrayList<>();
        for (int i = 0; i < states.size(); i++) {
            if (states.get(i) == State.FLAGGED) {
                flagged.add(numbers.get(i));
            }
        }
        return Collections.unmodifiableList(flagged);
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final TextView number;

        Holder(@NonNull View itemView) {
            super(itemView);
            number = itemView.findViewById(R.id.tv_question_number);
        }

        void bind(int value, @NonNull State state) {
            number.setText(String.valueOf(value));

            int background;
            int textColor;

            switch (state) {
                case ANSWERED:
                    background = R.drawable.bg_rectangle_10radius_blue;
                    textColor = R.color.white;
                    break;
                case FLAGGED:
                    background = R.drawable.bg_rectangle_10radius_white_stroke_orange;
                    textColor = R.color.study_navy;
                    break;
                case UNANSWERED:
                default:
                    background = R.drawable.bg_rectangle_10radius_white_stroke_gray_border_light;
                    textColor = R.color.study_navy;
                    break;
            }

            number.setBackgroundResource(background);
            number.setTextColor(ContextCompat.getColor(itemView.getContext(), textColor));
        }
    }
}