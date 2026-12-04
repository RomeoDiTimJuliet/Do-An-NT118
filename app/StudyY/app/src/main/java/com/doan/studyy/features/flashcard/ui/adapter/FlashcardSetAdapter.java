package com.doan.studyy.features.flashcard.ui.adapter;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.databinding.S03FlashcardSetItemBinding;
import com.doan.studyy.features.flashcard.ui.SwipeToDeleteLayout;

import java.util.Locale;

public class FlashcardSetAdapter
        extends ListAdapter<StudyYDb.FlashcardSetEntity, FlashcardSetAdapter.ViewHolder> {

    public interface OnSetActionListener {
        void onOpenSet(@NonNull StudyYDb.FlashcardSetEntity set);

        void onEditSet(@NonNull StudyYDb.FlashcardSetEntity set);

        void onDeleteSet(@NonNull StudyYDb.FlashcardSetEntity set);
    }

    private final OnSetActionListener listener;

    public FlashcardSetAdapter(@NonNull OnSetActionListener listener) {
        super(new DiffCallback());
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        Context context = parent.getContext();
        S03FlashcardSetItemBinding rowBinding = S03FlashcardSetItemBinding.inflate(
                LayoutInflater.from(context), parent, false
        );
        SwipeToDeleteLayout swipeLayout = new SwipeToDeleteLayout(
                context,
                rowBinding.getRoot(),
                context.getString(R.string.flashcard_action_delete),
                context.getString(R.string.flashcard_action_edit)
        );
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 10f, context.getResources().getDisplayMetrics()
        ));
        swipeLayout.setLayoutParams(params);
        return new ViewHolder(swipeLayout, rowBinding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position), listener);
    }

    public static final class ViewHolder extends RecyclerView.ViewHolder {
        private final SwipeToDeleteLayout swipeLayout;
        private final S03FlashcardSetItemBinding binding;

        ViewHolder(@NonNull SwipeToDeleteLayout swipeLayout, @NonNull S03FlashcardSetItemBinding binding) {
            super(swipeLayout);
            this.swipeLayout = swipeLayout;
            this.binding = binding;
        }

        void bind(@NonNull StudyYDb.FlashcardSetEntity item, @NonNull OnSetActionListener listener) {
            binding.tvFlashcardSetTitle.setText(item.name != null ? item.name : "");
            binding.tvFlashcardSetCount.setText(String.format(
                    Locale.getDefault(), "%d thẻ", item.cardCount
            ));
            binding.btnFlashcardSetRoot.setOnClickListener(v -> listener.onOpenSet(item));
            swipeLayout.setSwipeEnabled(item.isOwner);
            swipeLayout.setOnSwipeListener(() -> listener.onDeleteSet(item));
            swipeLayout.setOnEditListener(() -> listener.onEditSet(item));
        }
    }

    private static final class DiffCallback extends DiffUtil.ItemCallback<StudyYDb.FlashcardSetEntity> {
        @Override
        public boolean areItemsTheSame(
                @NonNull StudyYDb.FlashcardSetEntity oldItem,
                @NonNull StudyYDb.FlashcardSetEntity newItem
        ) {
            return oldItem.setId == newItem.setId;
        }

        @Override
        public boolean areContentsTheSame(
                @NonNull StudyYDb.FlashcardSetEntity oldItem,
                @NonNull StudyYDb.FlashcardSetEntity newItem
        ) {
            return oldItem.equals(newItem);
        }
    }
}
