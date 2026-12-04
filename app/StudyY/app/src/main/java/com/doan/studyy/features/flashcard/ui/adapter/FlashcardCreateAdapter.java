package com.doan.studyy.features.flashcard.ui.adapter;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S03FlashcardCardInputItemBinding;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardCreateViewModel;

import java.util.ArrayList;
import java.util.List;

public class FlashcardCreateAdapter extends RecyclerView.Adapter<FlashcardCreateAdapter.ViewHolder> {

    public interface CardListener {
        void onDeleteCard(int position);

        void onPickImage(int position, boolean front);

        boolean onRemoveImage(int position, boolean front);
    }

    private List<FlashcardCreateViewModel.CardDraft> items = new ArrayList<>();
    private final CardListener listener;

    public FlashcardCreateAdapter(@NonNull CardListener listener) {
        this.listener = listener;
    }

    public void submitItems(@NonNull List<FlashcardCreateViewModel.CardDraft> list) {
        this.items = list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        S03FlashcardCardInputItemBinding binding = S03FlashcardCardInputItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(items.get(position), position, items.size(), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static final class ViewHolder extends RecyclerView.ViewHolder {
        private final S03FlashcardCardInputItemBinding binding;
        private TextWatcher frontWatcher;
        private TextWatcher backWatcher;

        ViewHolder(@NonNull S03FlashcardCardInputItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(
                @NonNull FlashcardCreateViewModel.CardDraft draft,
                int position,
                int totalCount,
                @NonNull CardListener listener
        ) {
            binding.tvFlashcardCardLabel.setText(
                    itemView.getContext().getString(R.string.flashcard_card_label, position + 1)
            );
            binding.btnFlashcardDeleteCard.setVisibility(totalCount > 1 ? View.VISIBLE : View.INVISIBLE);

            if (frontWatcher != null) {
                binding.etFlashcardFrontTerm.removeTextChangedListener(frontWatcher);
            }
            if (backWatcher != null) {
                binding.etFlashcardBackDefinition.removeTextChangedListener(backWatcher);
            }

            binding.etFlashcardFrontTerm.setText(draft.term);
            binding.etFlashcardBackDefinition.setText(draft.definition);

            frontWatcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    draft.term = s.toString();
                }
            };
            binding.etFlashcardFrontTerm.addTextChangedListener(frontWatcher);

            backWatcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    draft.definition = s.toString();
                }
            };
            binding.etFlashcardBackDefinition.addTextChangedListener(backWatcher);

            binding.btnFlashcardDeleteCard.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onDeleteCard(pos);
                }
            });

            binding.btnFlashcardImageFront.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onPickImage(pos, true);
                }
            });
            binding.btnFlashcardImageBack.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onPickImage(pos, false);
                }
            });

            binding.btnFlashcardImageFront.setOnLongClickListener(v -> {
                int pos = getBindingAdapterPosition();
                return pos != RecyclerView.NO_POSITION && listener.onRemoveImage(pos, true);
            });
            binding.btnFlashcardImageBack.setOnLongClickListener(v -> {
                int pos = getBindingAdapterPosition();
                return pos != RecyclerView.NO_POSITION && listener.onRemoveImage(pos, false);
            });

            tint(binding.btnFlashcardImageFront, draft.hasImage(true));
            tint(binding.btnFlashcardImageBack, draft.hasImage(false));
        }

        private void tint(@NonNull ImageView button, boolean hasImage) {
            if (hasImage) {
                button.setColorFilter(ContextCompat.getColor(itemView.getContext(), R.color.study_green));
            } else {
                button.clearColorFilter();
            }
        }
    }
}
