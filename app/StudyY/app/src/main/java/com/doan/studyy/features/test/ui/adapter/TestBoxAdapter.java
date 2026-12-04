package com.doan.studyy.features.test.ui.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.databinding.S04TestBoxItemBinding;
import com.doan.studyy.features.test.data.model.TestBox;

import java.util.Objects;

public class TestBoxAdapter extends ListAdapter<TestBox, TestBoxAdapter.ViewHolder> {

    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(TestBox item);
        void onShareClick(TestBox item);
    }

    public TestBoxAdapter(OnItemClickListener listener) {
        super(new DiffCallback());
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        S04TestBoxItemBinding binding = S04TestBoxItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TestBox item = getItem(position);
        holder.binding.tvTestItem.setText(item.getTitle() != null ? item.getTitle() : "");
        holder.binding.tvTestItem2.setText(item.getDescription() != null ? item.getDescription() : "");

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });

        holder.binding.btnTestShare.setOnClickListener(v -> {
            if (listener != null) {
                listener.onShareClick(item);
            }
        });
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final S04TestBoxItemBinding binding;

        ViewHolder(@NonNull S04TestBoxItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    static class DiffCallback extends DiffUtil.ItemCallback<TestBox> {
        @Override
        public boolean areItemsTheSame(@NonNull TestBox oldItem, @NonNull TestBox newItem) {
            return oldItem.getTestId() == newItem.getTestId()
                    && oldItem.getAttemptId() == newItem.getAttemptId()
                    && Objects.equals(oldItem.getId(), newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull TestBox oldItem, @NonNull TestBox newItem) {
            return oldItem.getTestId() == newItem.getTestId()
                    && oldItem.getAttemptId() == newItem.getAttemptId()
                    && oldItem.isOwner() == newItem.isOwner()
                    && oldItem.getQuestionCount() == newItem.getQuestionCount()
                    && oldItem.getDurationSeconds() == newItem.getDurationSeconds()
                    && Objects.equals(oldItem.getTitle(), newItem.getTitle())
                    && Objects.equals(oldItem.getDescription(), newItem.getDescription())
                    && Objects.equals(oldItem.getStatus(), newItem.getStatus())
                    && Objects.equals(oldItem.getCode(), newItem.getCode());
        }
    }
}
