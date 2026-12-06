package com.doan.studyy.features.test.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.databinding.S04TestWrongItemBinding;
import com.doan.studyy.features.test.data.model.ReviewWrong;

import java.util.List;

public class ReviewWrongAdapter extends RecyclerView.Adapter<ReviewWrongAdapter.Holder> {

    private final List<ReviewWrong> items;

    public ReviewWrongAdapter(List<ReviewWrong> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        S04TestWrongItemBinding itemBinding = S04TestWrongItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(itemBinding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        ReviewWrong item = items.get(position);

        String qText = item.getQuestionText() != null ? item.getQuestionText() : "";
        h.binding.tvTestWrongItemTitle.setText("Câu " + (item.getQuestionIndex() + 1) + ": " + qText);
        String picked = item.getPickedOptionText();
        String yours = (picked == null || picked.trim().isEmpty())
                ? "Bạn chưa trả lời"
                : "Bạn chọn: " + picked;
        String correct = item.getCorrectOptionText() != null ? item.getCorrectOptionText() : "";
        h.binding.tvTestWrongItemDetails.setText(yours + "\nĐáp án đúng: " + correct);
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    public static final class Holder extends RecyclerView.ViewHolder {
        public final S04TestWrongItemBinding binding;

        public Holder(@NonNull S04TestWrongItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
