package com.doan.studyy.features.test.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.features.test.data.TestSession;

/**
 * Lưới số thứ tự câu hỏi ở màn "Sơ đồ câu hỏi", đọc trạng thái thật từ
 * {@link TestSession}. Bấm một ô thì báo vị trí câu qua {@link OnPick}.
 */
final class QuestionGridAdapter extends RecyclerView.Adapter<QuestionGridAdapter.Holder> {

    interface OnPick {
        void onPick(int index);
    }

    private final TestSession session;
    private final OnPick onPick;

    QuestionGridAdapter(@NonNull TestSession session, @NonNull OnPick onPick) {
        this.session = session;
        this.onPick = onPick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.s04_test_small_box_item, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(position, session, onPick);
    }

    @Override
    public int getItemCount() {
        return session.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {

        private final TextView number;

        Holder(@NonNull View itemView) {
            super(itemView);
            number = itemView.findViewById(R.id.tv_test_small_box_root);
        }

        void bind(int index, @NonNull TestSession session, @NonNull OnPick onPick) {
            number.setText(String.valueOf(index + 1));

            int background;
            int textColor;
            if (session.isFlagged(index)) {
                background = R.drawable.bg_rectangle_10radius_white_stroke_orange;
                textColor = R.color.study_navy;
            } else if (session.answer(index) >= 0) {
                background = R.drawable.bg_rectangle_10radius_blue;
                textColor = R.color.white;
            } else {
                background = R.drawable.bg_rectangle_10radius_white_stroke_gray_border_light;
                textColor = R.color.study_navy;
            }
            number.setBackgroundResource(background);
            number.setTextColor(ContextCompat.getColor(itemView.getContext(), textColor));
            number.setOnClickListener(v -> onPick.onPick(index));
        }
    }
}
