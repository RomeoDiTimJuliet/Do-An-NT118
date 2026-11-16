package com.doan.studyy.features.flashcard.ui;

import android.content.ContentResolver;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.databinding.S03FlashcardCardInputItemBinding;
import com.doan.studyy.databinding.S03FlashcardCreateFragmentBinding;
import com.doan.studyy.features.flashcard.data.ImageCompressor;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardCreateViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Man hinh "Tao bo the" (module 3), ban so luoc.
 *
 * <p>Hai o the co san trong layout cong them cac o dung tu
 * {@code s03_flashcard_card_input_item} khi bam "Them the". Bam nut anh cua
 * tung mat de chon anh tu may (nhan giu de bo); anh duoc nen roi gui len sau
 * khi bo the da tao xong. Giao dien chi tiet de nguoi lam giao dien hoan thien.
 */
public final class FlashcardCreateFragment extends BaseScreenFragment {

    private static final int MAX_CARDS = 500;

    /** Mot o nhap the cung anh da chon cho hai mat. */
    private static final class Slot {
        final EditText term;
        final EditText definition;
        final ImageView frontButton;
        final ImageView backButton;
        @Nullable
        final View root;
        @Nullable
        byte[] frontData;
        @Nullable
        byte[] backData;

        Slot(
                @NonNull EditText term,
                @NonNull EditText definition,
                @NonNull ImageView frontButton,
                @NonNull ImageView backButton,
                @Nullable View root
        ) {
            this.term = term;
            this.definition = definition;
            this.frontButton = frontButton;
            this.backButton = backButton;
            this.root = root;
        }
    }

    private S03FlashcardCreateFragmentBinding binding;
    private FlashcardCreateViewModel viewModel;

    private final List<Slot> fixedSlots = new ArrayList<>();
    private final List<Slot> extraSlots = new ArrayList<>();

    @Nullable
    private Slot pickSlot;
    private boolean pickFront;

    private List<FlashcardCreateViewModel.PendingImage> pendingImages = Collections.emptyList();
    private boolean saveHandled;

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onImagePicked);

    public FlashcardCreateFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S03FlashcardCreateFragmentBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(FlashcardCreateViewModel.class);
        fixedSlots.clear();
        extraSlots.clear();

        Slot first = new Slot(binding.etFlashcardTerm1, binding.etFlashcardDefinition1,
                binding.btnFlashcardImageFront1, binding.btnFlashcardImageBack1, null);
        Slot second = new Slot(binding.etFlashcardTerm2, binding.etFlashcardDefinition2,
                binding.btnFlashcardImageFront2, binding.btnFlashcardImageBack2, null);
        fixedSlots.add(first);
        fixedSlots.add(second);
        bindImageButtons(first);
        bindImageButtons(second);

        binding.btnFlashcardAddCard.setOnClickListener(v -> addCardRow());
        binding.btnFlashcardSave.setOnClickListener(v -> save());

        binding.btnFlashcardDeleteCard1.setOnClickListener(v -> clear(first));
        binding.btnFlashcardDeleteCard2.setOnClickListener(v -> clear(second));

        viewModel.getSaveState().observe(getViewLifecycleOwner(), this::onSaveState);
        viewModel.getImageFailures().observe(getViewLifecycleOwner(), failed -> {
            if (failed == null) {
                return;
            }
            viewModel.clearImageResult();
            if (failed > 0) {
                Toast.makeText(requireContext(),
                        getString(R.string.toast_flashcard_image_upload_failed, failed),
                        Toast.LENGTH_LONG).show();
            }
            NavHostFragment.findNavController(this).popBackStack();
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
        fixedSlots.clear();
        extraSlots.clear();
        pickSlot = null;
        super.onDestroyView();
    }

    private void onSaveState(@Nullable Resource<FlashcardSetRemote> resource) {
        if (binding == null || resource == null) {
            return;
        }

        if (resource.isLoading()) {
            binding.btnFlashcardSave.setEnabled(false);
            return;
        }
        binding.btnFlashcardSave.setEnabled(true);

        if (!resource.isSuccess() || saveHandled) {
            return;
        }
        saveHandled = true;

        FlashcardSetRemote saved = resource.getData();
        if (pendingImages.isEmpty() || saved == null) {
            Toast.makeText(requireContext(), "Đã lưu bộ thẻ", Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }

        binding.btnFlashcardSave.setEnabled(false);
        Toast.makeText(requireContext(), "Đã lưu bộ thẻ, đang gửi ảnh...", Toast.LENGTH_SHORT).show();
        viewModel.uploadImages(saved.getCards(), pendingImages);
    }

    private void bindImageButtons(@NonNull Slot slot) {
        slot.frontButton.setOnClickListener(v -> pickImage(slot, true));
        slot.backButton.setOnClickListener(v -> pickImage(slot, false));
        slot.frontButton.setOnLongClickListener(v -> removeImage(slot, true));
        slot.backButton.setOnLongClickListener(v -> removeImage(slot, false));
    }

    private void pickImage(@NonNull Slot slot, boolean front) {
        pickSlot = slot;
        pickFront = front;
        imagePicker.launch("image/*");
    }

    private void onImagePicked(@Nullable Uri uri) {
        Slot slot = pickSlot;
        boolean front = pickFront;
        pickSlot = null;

        if (uri == null || slot == null || binding == null) {
            return;
        }

        final ContentResolver resolver = requireContext().getContentResolver();
        final View root = binding.getRoot();

        new Thread(() -> {
            byte[] data = ImageCompressor.compress(resolver, uri);
            root.post(() -> {
                if (binding == null) {
                    return;
                }
                if (data == null) {
                    Toast.makeText(requireContext(),
                            R.string.toast_flashcard_image_unreadable, Toast.LENGTH_SHORT).show();
                    return;
                }
                setImage(slot, front, data);
                Toast.makeText(requireContext(),
                        R.string.toast_flashcard_image_selected, Toast.LENGTH_SHORT).show();
            });
        }, "flashcard-image-compress").start();
    }

    private boolean removeImage(@NonNull Slot slot, boolean front) {
        if ((front ? slot.frontData : slot.backData) == null) {
            return false;
        }
        setImage(slot, front, null);
        Toast.makeText(requireContext(), R.string.toast_flashcard_image_cleared, Toast.LENGTH_SHORT).show();
        return true;
    }

    private void setImage(@NonNull Slot slot, boolean front, @Nullable byte[] data) {
        ImageView button = front ? slot.frontButton : slot.backButton;
        if (front) {
            slot.frontData = data;
        } else {
            slot.backData = data;
        }
        if (data == null) {
            button.clearColorFilter();
        } else {
            button.setColorFilter(ContextCompat.getColor(requireContext(), R.color.study_blue));
        }
    }

    private void clear(@NonNull Slot slot) {
        slot.term.setText("");
        slot.definition.setText("");
        setImage(slot, true, null);
        setImage(slot, false, null);
    }

    private void addCardRow() {
        if (extraSlots.size() + 2 >= MAX_CARDS) {
            Toast.makeText(requireContext(), "Mỗi bộ tối đa 500 thẻ", Toast.LENGTH_SHORT).show();
            return;
        }

        S03FlashcardCardInputItemBinding row = S03FlashcardCardInputItemBinding.inflate(
                getLayoutInflater(), binding.llFlashcardContainer, false);
        row.tvFlashcardCardLabel.setText("Thẻ " + (extraSlots.size() + 3));

        Slot slot = new Slot(row.etFlashcardFrontTerm, row.etFlashcardBackDefinition,
                row.btnFlashcardImageFront, row.btnFlashcardImageBack, row.getRoot());
        bindImageButtons(slot);

        row.btnFlashcardDeleteCard.setOnClickListener(v -> {
            binding.llFlashcardContainer.removeView(row.getRoot());
            extraSlots.remove(slot);
        });

        extraSlots.add(slot);
        binding.llFlashcardContainer.addView(row.getRoot());
    }

    private void save() {
        String name = binding.etFlashcardSetName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Nhập tên bộ thẻ", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Slot> all = new ArrayList<>(fixedSlots);
        all.addAll(extraSlots);

        List<FlashcardInputBody> cards = new ArrayList<>();
        List<FlashcardCreateViewModel.PendingImage> images = new ArrayList<>();
        for (Slot slot : all) {
            String front = slot.term.getText().toString().trim();
            String back = slot.definition.getText().toString().trim();
            if (front.isEmpty() || back.isEmpty()) {
                continue;
            }
            int index = cards.size();
            cards.add(new FlashcardInputBody(front, back));
            if (slot.frontData != null) {
                images.add(new FlashcardCreateViewModel.PendingImage(index, true, slot.frontData));
            }
            if (slot.backData != null) {
                images.add(new FlashcardCreateViewModel.PendingImage(index, false, slot.backData));
            }
        }

        pendingImages = images;
        saveHandled = false;

        String description = binding.etFlashcardDescription.getText().toString().trim();
        viewModel.create(name, description.isEmpty() ? null : description, null, cards);
    }
}
