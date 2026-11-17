package com.doan.studyy.features.flashcard.ui;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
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
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.databinding.S03FlashcardCardInputItemBinding;
import com.doan.studyy.databinding.S03FlashcardCreateFragmentBinding;
import com.doan.studyy.features.flashcard.data.FlashcardImageLoader;
import com.doan.studyy.features.flashcard.data.ImageCompressor;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardCreateViewModel;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardSetViewModel;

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
        /** Id the tren server khi dang sua bo; null la the moi. */
        @Nullable
        Long cardId;
        boolean hadFront;
        boolean hadBack;
        /** Nguoi dung da bo anh dang luu tren server cua mat do. */
        boolean deleteFront;
        boolean deleteBack;

        boolean hasImage(boolean front) {
            return front
                    ? frontData != null || (hadFront && !deleteFront)
                    : backData != null || (hadBack && !deleteBack);
        }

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

    /** Khac 0 khi dang sua bo da co. */
    private long editSetId;
    private final List<Long> removedCardIds = new ArrayList<>();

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
        fixedSlots.add(first);
        bindImageButtons(first);

        binding.btnFlashcardAddCard.setOnClickListener(v -> addCardRow());
        binding.btnFlashcardSave.setOnClickListener(v -> save());

        Bundle args = getArguments();
        editSetId = args == null ? 0L : args.getLong(FlashcardLibFragment.ARG_SET_ID, 0L);
        if (editSetId != 0L) {
            setupEditMode();
        }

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

    /** Doi man tao thanh man sua: nap bo, dien san cac o, luu bang cac API sua. */
    private void setupEditMode() {
        binding.tvFlashcardTitle.setText(R.string.flashcard_edit_title);
        binding.btnFlashcardImport.setVisibility(View.GONE);

        FlashcardSetViewModel loader = new ViewModelProvider(this).get(FlashcardSetViewModel.class);
        loader.getSet().observe(getViewLifecycleOwner(), resource -> {
            if (binding == null || resource == null || !resource.isSuccess()
                    || resource.getData() == null) {
                return;
            }
            fillFromSet(resource.getData());
        });
        loader.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                loader.clearError();
            }
        });
        loader.load(editSetId);

        viewModel.getEditOutcome().observe(getViewLifecycleOwner(), outcome -> {
            if (binding == null || outcome == null) {
                return;
            }
            viewModel.clearEditOutcome();
            binding.btnFlashcardSave.setEnabled(true);
            if (outcome.errorMessage != null) {
                Toast.makeText(requireContext(), outcome.errorMessage, Toast.LENGTH_LONG).show();
                return;
            }
            if (outcome.failedImages > 0) {
                Toast.makeText(requireContext(),
                        getString(R.string.toast_flashcard_image_upload_failed, outcome.failedImages),
                        Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(requireContext(), R.string.toast_flashcard_updated,
                        Toast.LENGTH_SHORT).show();
            }
            NavHostFragment.findNavController(this).popBackStack();
        });
    }

    private void fillFromSet(@NonNull FlashcardSetRemote set) {
        // Xoa cac the dong cu neu view duoc dung lai.
        for (Slot slot : new ArrayList<>(extraSlots)) {
            if (slot.root != null) {
                binding.llFlashcardContainer.removeView(slot.root);
            }
        }
        extraSlots.clear();
        removedCardIds.clear();

        binding.etFlashcardSetName.setText(set.getName());
        binding.etFlashcardDescription.setText(
                set.getDescription() == null ? "" : set.getDescription());

        List<FlashcardRemote> cards = set.getCards();
        for (int i = 0; i < cards.size(); i++) {
            FlashcardRemote card = cards.get(i);
            Slot slot = i == 0 ? fixedSlots.get(0) : addCardRow();
            if (slot == null) {
                break;
            }
            slot.cardId = card.getId();
            slot.hadFront = card.hasFrontImage();
            slot.hadBack = card.hasBackImage();
            slot.term.setText(card.getTerm());
            slot.definition.setText(card.getDefinition());
            slot.frontData = null;
            slot.backData = null;
            slot.deleteFront = false;
            slot.deleteBack = false;
            refreshImageTint(slot);
        }
    }

    private void saveEdit() {
        String name = binding.etFlashcardSetName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Nhập tên bộ thẻ", Toast.LENGTH_SHORT).show();
            return;
        }

        List<Slot> all = new ArrayList<>(fixedSlots);
        all.addAll(extraSlots);

        List<FlashcardCreateViewModel.EditCard> cards = new ArrayList<>();
        List<Long> removed = new ArrayList<>(removedCardIds);
        for (int i = 0; i < all.size(); i++) {
            Slot slot = all.get(i);
            String front = slot.term.getText().toString().trim();
            String back = slot.definition.getText().toString().trim();
            if (front.isEmpty() && back.isEmpty()) {
                // The de trong: neu la the cu thi coi nhu xoa.
                if (slot.cardId != null) {
                    removed.add(slot.cardId);
                }
                continue;
            }
            if (front.isEmpty() || back.isEmpty()) {
                Toast.makeText(requireContext(),
                        getString(R.string.toast_flashcard_card_incomplete, i + 1),
                        Toast.LENGTH_SHORT).show();
                return;
            }
            cards.add(new FlashcardCreateViewModel.EditCard(
                    slot.cardId, front, back, slot.frontData, slot.backData,
                    slot.deleteFront, slot.deleteBack));
        }

        binding.btnFlashcardSave.setEnabled(false);
        String description = binding.etFlashcardDescription.getText().toString().trim();
        viewModel.update(editSetId, name, description, cards, removed);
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
        slot.frontButton.setOnClickListener(v -> onImageClicked(slot, true));
        slot.backButton.setOnClickListener(v -> onImageClicked(slot, false));
        slot.frontButton.setOnLongClickListener(v -> removeImage(slot, true));
        slot.backButton.setOnLongClickListener(v -> removeImage(slot, false));
    }

    /** Mat chua co anh thi chon anh; da co anh thi mo man cat / thay anh. */
    private void onImageClicked(@NonNull Slot slot, boolean front) {
        if (!slot.hasImage(front)) {
            pickImage(slot, front);
            return;
        }
        byte[] data = front ? slot.frontData : slot.backData;
        if (data != null) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (bitmap != null) {
                showImageEditor(slot, front, bitmap);
            }
            return;
        }
        Long cardId = slot.cardId;
        if (cardId == null) {
            return;
        }
        FlashcardImageLoader.load(cardId, front ? "front" : "back", bitmap -> {
            if (binding == null) {
                return;
            }
            if (bitmap == null) {
                Toast.makeText(requireContext(),
                        R.string.toast_flashcard_image_unreadable, Toast.LENGTH_SHORT).show();
                return;
            }
            showImageEditor(slot, front, bitmap);
        });
    }

    private void showImageEditor(@NonNull Slot slot, boolean front, @NonNull Bitmap bitmap) {
        ImageEditDialog.show(requireContext(), bitmap, new ImageEditDialog.Listener() {
            @Override
            public void onCropped(@NonNull Bitmap cropped) {
                final View root = binding == null ? null : binding.getRoot();
                if (root == null) {
                    return;
                }
                new Thread(() -> {
                    byte[] data = ImageCompressor.compress(cropped);
                    root.post(() -> {
                        if (binding == null) {
                            return;
                        }
                        if (data == null) {
                            Toast.makeText(requireContext(),
                                    R.string.toast_flashcard_image_unreadable,
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        setImage(slot, front, data);
                    });
                }, "flashcard-image-crop").start();
            }

            @Override
            public void onReplace() {
                pickImage(slot, front);
            }
        });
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

    /** Bo anh vua chon va danh dau xoa anh dang luu tren server (xoa that khi bam luu). */
    private boolean removeImage(@NonNull Slot slot, boolean front) {
        if (!slot.hasImage(front)) {
            return false;
        }
        if (front) {
            slot.deleteFront = slot.hadFront;
        } else {
            slot.deleteBack = slot.hadBack;
        }
        setImage(slot, front, null);
        Toast.makeText(requireContext(), R.string.toast_flashcard_image_cleared, Toast.LENGTH_SHORT).show();
        return true;
    }

    private void setImage(@NonNull Slot slot, boolean front, @Nullable byte[] data) {
        if (front) {
            slot.frontData = data;
        } else {
            slot.backData = data;
        }
        refreshImageTint(slot);
    }

    /** Icon anh chuyen xanh la khi mat do da co anh (vua chon hoac da co tren server). */
    private void refreshImageTint(@NonNull Slot slot) {
        tint(slot.frontButton, slot.hasImage(true));
        tint(slot.backButton, slot.hasImage(false));
    }

    private void tint(@NonNull ImageView button, boolean hasImage) {
        if (hasImage) {
            button.setColorFilter(ContextCompat.getColor(requireContext(), R.color.study_green));
        } else {
            button.clearColorFilter();
        }
    }

    /** Danh so lai cac the them vao: the dau luon la "The 1", cac the dong bat dau tu 2. */
    private void renumberRows() {
        for (int i = 0; i < extraSlots.size(); i++) {
            View root = extraSlots.get(i).root;
            if (root == null) {
                continue;
            }
            TextView label = root.findViewById(R.id.tv_flashcard_card_label);
            label.setText(getString(R.string.flashcard_card_label, i + 2));
        }
    }

    @Nullable
    private Slot addCardRow() {
        if (extraSlots.size() + 1 >= MAX_CARDS) {
            Toast.makeText(requireContext(), "Mỗi bộ tối đa 500 thẻ", Toast.LENGTH_SHORT).show();
            return null;
        }

        S03FlashcardCardInputItemBinding row = S03FlashcardCardInputItemBinding.inflate(
                getLayoutInflater(), binding.llFlashcardContainer, false);

        Slot slot = new Slot(row.etFlashcardFrontTerm, row.etFlashcardBackDefinition,
                row.btnFlashcardImageFront, row.btnFlashcardImageBack, row.getRoot());
        bindImageButtons(slot);

        row.btnFlashcardDeleteCard.setOnClickListener(v -> {
            binding.llFlashcardContainer.removeView(row.getRoot());
            extraSlots.remove(slot);
            if (slot.cardId != null) {
                removedCardIds.add(slot.cardId);
            }
            if (pickSlot == slot) {
                pickSlot = null;
            }
            renumberRows();
        });

        extraSlots.add(slot);
        binding.llFlashcardContainer.addView(row.getRoot());
        renumberRows();
        return slot;
    }

    private void save() {
        if (editSetId != 0L) {
            saveEdit();
            return;
        }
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
