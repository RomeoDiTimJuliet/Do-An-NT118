package com.doan.studyy.features.test.ui.adapter;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.databinding.S04TestBookmarkedItemBinding;
import com.doan.studyy.features.test.data.model.TestBookmark;

import java.util.Objects;

public class TestBookmarkAdapter extends ListAdapter<TestBookmark, TestBookmarkAdapter.ViewHolder> {

    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(TestBookmark item);
    }

    public TestBookmarkAdapter(OnItemClickListener listener) {
        super(new DiffCallback());
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        S04TestBookmarkedItemBinding binding = S04TestBookmarkedItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TestBookmark item = getItem(position);
        holder.binding.tvTestBookmarkedTitle.setText("Câu " + item.getQuestionNumber());
        holder.binding.tvTestBookmarkedSubtitle.setText(item.getSubtitle() != null ? item.getSubtitle() : "");
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final S04TestBookmarkedItemBinding binding;

        ViewHolder(@NonNull S04TestBookmarkedItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    static class DiffCallback extends DiffUtil.ItemCallback<TestBookmark> {
        @Override
        public boolean areItemsTheSame(@NonNull TestBookmark oldItem, @NonNull TestBookmark newItem) {
            return oldItem.getIndex() == newItem.getIndex();
        }

        @Override
        public boolean areContentsTheSame(@NonNull TestBookmark oldItem, @NonNull TestBookmark newItem) {
            return oldItem.getQuestionNumber() == newItem.getQuestionNumber()
                    && Objects.equals(oldItem.getSubtitle(), newItem.getSubtitle());
        }
    }
}
