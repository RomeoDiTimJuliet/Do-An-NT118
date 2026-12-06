package com.doan.studyy.features.test.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S04TestSmallBoxItemBinding;
import com.doan.studyy.features.test.data.model.QuestionItem;

import java.util.Objects;

/**
 * Lưới số thứ tự câu hỏi ở màn "Sơ đồ câu hỏi", hiển thị trạng thái từng
 * {@link QuestionItem}. Bấm một ô thì báo vị trí câu qua {@link OnPick}.
 */
public final class QuestionGridAdapter extends ListAdapter<QuestionItem, QuestionGridAdapter.Holder> {

    public interface OnPick {
        void onPick(int index);
    }

    private final OnPick onPick;

    public QuestionGridAdapter(@NonNull OnPick onPick) {
        super(new DiffCallback());
        this.onPick = onPick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        S04TestSmallBoxItemBinding binding = S04TestSmallBoxItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        QuestionItem item = getItem(position);
        holder.bind(item, onPick);
    }

    public static final class Holder extends RecyclerView.ViewHolder {

        private final S04TestSmallBoxItemBinding binding;

        Holder(@NonNull S04TestSmallBoxItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull QuestionItem item, @NonNull OnPick onPick) {
            binding.tvTestSmallBoxRoot.setText(String.valueOf(item.getIndex() + 1));

            int background;
            int textColor;
            if (item.isFlagged()) {
                background = R.drawable.bg_rectangle_10radius_white_stroke_orange;
                textColor = R.color.study_navy;
            } else if (item.getAnswer() >= 0) {
                background = R.drawable.bg_rectangle_10radius_blue;
                textColor = R.color.white;
            } else {
                background = R.drawable.bg_rectangle_10radius_white_stroke_gray_border_light;
                textColor = R.color.study_navy;
            }
            binding.tvTestSmallBoxRoot.setBackgroundResource(background);
            binding.tvTestSmallBoxRoot.setTextColor(ContextCompat.getColor(itemView.getContext(), textColor));
            binding.tvTestSmallBoxRoot.setOnClickListener(v -> onPick.onPick(item.getIndex()));
        }
    }

    static class DiffCallback extends DiffUtil.ItemCallback<QuestionItem> {
        @Override
        public boolean areItemsTheSame(@NonNull QuestionItem oldItem, @NonNull QuestionItem newItem) {
            return oldItem.getIndex() == newItem.getIndex();
        }

        @Override
        public boolean areContentsTheSame(@NonNull QuestionItem oldItem, @NonNull QuestionItem newItem) {
            return Objects.equals(oldItem, newItem);
        }
    }
}
