package com.doan.studyy.features.flashcard.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.databinding.S03FlashcardCardInputItemBinding;
import com.doan.studyy.databinding.S03FlashcardCreateFragmentBinding;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardCreateViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Man hinh "Tao bo the" (module 3), ban so luoc.
 *
 * <p>Hai o the co san trong layout cong them cac o dung tu
 * {@code s03_flashcard_card_input_item} khi bam "Them the". Anh minh hoa chua
 * lam. Giao dien chi tiet de nguoi lam giao dien hoan thien.
 */
public final class FlashcardCreateFragment extends BaseScreenFragment {

    private static final int MAX_CARDS = 500;

    private S03FlashcardCreateFragmentBinding binding;
    private FlashcardCreateViewModel viewModel;

    private final List<S03FlashcardCardInputItemBinding> extraCards = new ArrayList<>();

    public FlashcardCreateFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S03FlashcardCreateFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(FlashcardCreateViewModel.class);
        extraCards.clear();

        binding.btnFlashcardAddCard.setOnClickListener(v -> addCardRow());
        binding.btnFlashcardSave.setOnClickListener(v -> save());

        binding.btnFlashcardDeleteCard1.setOnClickListener(v -> clear(
                binding.etFlashcardTerm1, binding.etFlashcardDefinition1));
        binding.btnFlashcardDeleteCard2.setOnClickListener(v -> clear(
                binding.etFlashcardTerm2, binding.etFlashcardDefinition2));

        viewModel.getSaveState().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null && resource.isSuccess()) {
                Toast.makeText(requireContext(), "Đã lưu bộ thẻ", Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).popBackStack();
            }
        });
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        extraCards.clear();
        super.onDestroyView();
    }

    private static void clear(@NonNull EditText term, @NonNull EditText definition) {
        term.setText("");
        definition.setText("");
    }

    private void addCardRow() {
        if (extraCards.size() + 2 >= MAX_CARDS) {
            Toast.makeText(requireContext(), "Mỗi bộ tối đa 500 thẻ", Toast.LENGTH_SHORT).show();
            return;
        }

        S03FlashcardCardInputItemBinding row = S03FlashcardCardInputItemBinding.inflate(
                getLayoutInflater(), binding.llFlashcardContainer, false);
        row.tvFlashcardCardLabel.setText("Thẻ " + (extraCards.size() + 3));
        row.btnFlashcardDeleteCard.setOnClickListener(v -> {
            binding.llFlashcardContainer.removeView(row.getRoot());
            extraCards.remove(row);
        });

        extraCards.add(row);
        binding.llFlashcardContainer.addView(row.getRoot());
    }

    private void save() {
        String name = binding.etFlashcardSetName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Nhập tên bộ thẻ", Toast.LENGTH_SHORT).show();
            return;
        }

        List<FlashcardInputBody> cards = new ArrayList<>();
        collect(cards, binding.etFlashcardTerm1, binding.etFlashcardDefinition1);
        collect(cards, binding.etFlashcardTerm2, binding.etFlashcardDefinition2);
        for (S03FlashcardCardInputItemBinding row : extraCards) {
            collect(cards, row.etFlashcardFrontTerm, row.etFlashcardBackDefinition);
        }

        String description = binding.etFlashcardDescription.getText().toString().trim();
        viewModel.create(name, description.isEmpty() ? null : description, null, cards);
    }

    /** Chi lay the nhap du hai mat; the bo trong bi bo qua. */
    private static void collect(
            @NonNull List<FlashcardInputBody> out,
            @NonNull EditText term,
            @NonNull EditText definition
    ) {
        String front = term.getText().toString().trim();
        String back = definition.getText().toString().trim();
        if (!front.isEmpty() && !back.isEmpty()) {
            out.add(new FlashcardInputBody(front, back));
        }
    }
}
