package com.doan.studyy.features.flashcard.ui;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.databinding.S03FlashcardCreateFragmentBinding;
import com.doan.studyy.features.flashcard.data.FlashcardImageLoader;
import com.doan.studyy.features.flashcard.data.ImageCompressor;
import com.doan.studyy.features.flashcard.ui.adapter.FlashcardCreateAdapter;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardCreateViewModel;
import com.doan.studyy.features.flashcard.viewmodel.FlashcardViewModel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Màn hình "Tạo / Sửa bộ thẻ" (module 3).
 */
public final class FlashcardCreateFragment extends BaseScreenFragment {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private S03FlashcardCreateFragmentBinding binding;
    private FlashcardCreateViewModel viewModel;
    private FlashcardCreateAdapter adapter;

    // vị trí thẻ và mặt thẻ đang chờ chọn ảnh
    private int pickPosition = -1;
    private boolean pickFront;

    private List<FlashcardCreateViewModel.PendingImage> pendingImages = Collections.emptyList();
    private boolean saveHandled;

    /** Khác 0 khi đang sửa bộ đã có. */
    private long editSetId;
    /** Che do sua: da biet visibility that (tu cache/server hoac nguoi dung vua gat) hay chua. */
    private boolean visibilityKnown;
    private boolean visibilityTouchedByUser;

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onImagePicked);

    public FlashcardCreateFragment() {
    }


    // ==================== VÒNG ĐỜI (LIFECYCLE) ====================
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S03FlashcardCreateFragmentBinding.bind(view);

        viewModel = new ViewModelProvider(
                this,
                new FlashcardViewModel.Factory(requireActivity().getApplication())
        ).get(FlashcardCreateViewModel.class);

        Bundle args = getArguments();
        editSetId = args == null ? 0L : args.getLong(FlashcardBaseFragment.ARG_SET_ID, 0L);

        // ================= Gọi các hàm setup ban đầu =================
        setupRecyclerView();
        displayDraftsAndSetInfo();
        observeSaveOutcomes();
        setupUserActions();

        if (editSetId != 0L) {
            setupEditMode();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // giải phóng adapter và view khi fragment bị hủy giao diện để tránh rò rỉ bộ nhớ
        adapter = null;
        binding = null;
    }


    // ==================== HIỂN THỊ DỮ LIỆU (DISPLAY DATA) ====================

    // Khởi tạo danh sách nhập thẻ trong RecyclerView
    private void setupRecyclerView() {
        adapter = new FlashcardCreateAdapter(new FlashcardCreateAdapter.CardListener() {
            @Override
            public void onDeleteCard(int position) {
                if (pickPosition == position) {
                    pickPosition = -1;
                }
                viewModel.removeCardDraft(position);
            }

            @Override
            public void onPickImage(int position, boolean front) {
                onImageClicked(position, front);
            }

            @Override
            public boolean onRemoveImage(int position, boolean front) {
                return removeImage(position, front);
            }
        });
        binding.rvFlashcardCardsContainer.setAdapter(adapter);
    }

    // Hiển thị danh sách thẻ nháp và thông tin tên/mô tả bộ thẻ
    private void displayDraftsAndSetInfo() {
        viewModel.getDrafts().observe(getViewLifecycleOwner(), drafts -> {
            if (adapter != null && drafts != null) {
                adapter.submitItems(drafts);
            }
        });

        viewModel.getSetName().observe(getViewLifecycleOwner(), name -> {
            if (binding != null && name != null
                    && !name.equals(binding.etFlashcardSetName.getText().toString())) {
                binding.etFlashcardSetName.setText(name);
            }
        });

        binding.swFlashcardPublic.setOnClickListener(v -> {
            visibilityTouchedByUser = true;
            visibilityKnown = true;
        });
        viewModel.getPublicSet().observe(getViewLifecycleOwner(), isPublic -> {
            if (binding != null && isPublic != null && !visibilityTouchedByUser) {
                binding.swFlashcardPublic.setChecked(isPublic);
                visibilityKnown = true;
            }
        });

        viewModel.getSetDescription().observe(getViewLifecycleOwner(), description -> {
            if (binding != null && description != null
                    && !description.equals(binding.etFlashcardDescription.getText().toString())) {
                binding.etFlashcardDescription.setText(description);
            }
        });
    }

    // Lắng nghe kết quả lưu bộ thẻ, tải ảnh và thông báo lỗi
    private void observeSaveOutcomes() {
        viewModel.getSaveState().observe(getViewLifecycleOwner(), this::onSaveState);

        viewModel.getImageFailures().observe(getViewLifecycleOwner(), failed -> {
            if (failed == null) {
                return;
            }
            viewModel.clearImageResult();
            if (failed > 0) {
                Toast.makeText(
                        requireContext(),
                        getString(R.string.toast_flashcard_image_upload_failed, failed),
                        Toast.LENGTH_LONG
                ).show();
            }
            NavHostFragment.findNavController(this).popBackStack();
        });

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
                Toast.makeText(
                        requireContext(),
                        getString(R.string.toast_flashcard_image_upload_failed, outcome.failedImages),
                        Toast.LENGTH_LONG
                ).show();
            } else {
                Toast.makeText(requireContext(), R.string.toast_flashcard_updated, Toast.LENGTH_SHORT).show();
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

    /** Đổi màn tạo thành màn sửa: nạp bộ từ RoomDB + server API. */
    private void setupEditMode() {
        binding.tvFlashcardTitle.setText(R.string.flashcard_edit_title);
        binding.btnFlashcardImport.setVisibility(View.GONE);
        viewModel.loadForEdit(editSetId);
    }


    // ==================== TƯƠNG TÁC NGƯỜI DÙNG (USER INTERACTION) ====================

    private void setupUserActions() {
        binding.btnFlashcardAddCard.setOnClickListener(v -> {
            if (!viewModel.addCardDraft()) {
                Toast.makeText(requireContext(), "Mỗi bộ tối đa 500 thẻ", Toast.LENGTH_SHORT).show();
            }
        });
        binding.btnFlashcardSave.setOnClickListener(v -> save());
    }

    /** Mặt chưa có ảnh thì chọn ảnh; đã có ảnh thì mở màn cắt / thay ảnh. */
    private void onImageClicked(int position, boolean front) {
        List<FlashcardCreateViewModel.CardDraft> drafts = viewModel.getCurrentDrafts();
        if (position < 0 || position >= drafts.size()) {
            return;
        }
        FlashcardCreateViewModel.CardDraft draft = drafts.get(position);
        if (!draft.hasImage(front)) {
            pickImage(position, front);
            return;
        }

        byte[] data = front ? draft.frontData : draft.backData;
        if (data != null) {
            Bitmap bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (bitmap != null) {
                showImageEditor(position, front, bitmap);
            }
            return;
        }

        Long cardId = draft.cardId;
        if (cardId == null) {
            return;
        }
        String localPath = front ? draft.frontImagePath : draft.backImagePath;
        FlashcardImageLoader.load(
                requireContext(),
                cardId,
                front ? "front" : "back",
                localPath,
                front ? draft.hadFront : draft.hadBack,
                bitmap -> {
                    if (binding == null) {
                        return;
                    }
                    if (bitmap == null) {
                        Toast.makeText(
                                requireContext(),
                                R.string.toast_flashcard_image_unreadable,
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }
                    showImageEditor(position, front, bitmap);
                }
        );
    }

    private void showImageEditor(int position, boolean front, @NonNull Bitmap bitmap) {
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
                            Toast.makeText(
                                    requireContext(),
                                    R.string.toast_flashcard_image_unreadable,
                                    Toast.LENGTH_SHORT
                            ).show();
                            return;
                        }
                        viewModel.setCardImage(position, front, data);
                    });
                }, "flashcard-image-crop").start();
            }

            @Override
            public void onReplace() {
                pickImage(position, front);
            }
        });
    }

    private void pickImage(int position, boolean front) {
        pickPosition = position;
        pickFront = front;
        imagePicker.launch("image/*");
    }

    private void onImagePicked(@Nullable Uri uri) {
        int position = pickPosition;
        boolean front = pickFront;
        pickPosition = -1;

        if (uri == null || position < 0 || binding == null) {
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
                    Toast.makeText(
                            requireContext(),
                            R.string.toast_flashcard_image_unreadable,
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }
                viewModel.setCardImage(position, front, data);
                Toast.makeText(
                        requireContext(),
                        R.string.toast_flashcard_image_selected,
                        Toast.LENGTH_SHORT
                ).show();
            });
        }, "flashcard-image-compress").start();
    }

    /** Bỏ ảnh vừa chọn và đánh dấu xóa ảnh đang lưu trên server (xóa thật khi bấm lưu). */
    private boolean removeImage(int position, boolean front) {
        if (!viewModel.clearCardImage(position, front)) {
            return false;
        }
        Toast.makeText(requireContext(), R.string.toast_flashcard_image_cleared, Toast.LENGTH_SHORT).show();
        return true;
    }


    // ==================== LƯU & ĐIỀU HƯỚNG (SAVE & NAVIGATION) ====================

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

        List<FlashcardInputBody> cards = new ArrayList<>();
        List<FlashcardCreateViewModel.PendingImage> images = new ArrayList<>();
        for (FlashcardCreateViewModel.CardDraft draft : viewModel.getCurrentDrafts()) {
            String front = draft.term.trim();
            String back = draft.definition.trim();
            if (front.isEmpty() || back.isEmpty()) {
                continue;
            }
            int index = cards.size();
            cards.add(new FlashcardInputBody(front, back));
            if (draft.frontData != null) {
                images.add(new FlashcardCreateViewModel.PendingImage(index, true, draft.frontData));
            }
            if (draft.backData != null) {
                images.add(new FlashcardCreateViewModel.PendingImage(index, false, draft.backData));
            }
        }

        pendingImages = images;
        saveHandled = false;

        String description = binding.etFlashcardDescription.getText().toString().trim();
        viewModel.create(name, description.isEmpty() ? null : description, visibility(), cards);
    }

    private void saveEdit() {
        String name = binding.etFlashcardSetName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Nhập tên bộ thẻ", Toast.LENGTH_SHORT).show();
            return;
        }

        List<FlashcardCreateViewModel.CardDraft> all = viewModel.getCurrentDrafts();
        List<FlashcardCreateViewModel.EditCard> cards = new ArrayList<>();
        List<Long> removed = viewModel.getRemovedCardIds();

        for (int i = 0; i < all.size(); i++) {
            FlashcardCreateViewModel.CardDraft draft = all.get(i);
            String front = draft.term.trim();
            String back = draft.definition.trim();
            if (front.isEmpty() && back.isEmpty()) {
                if (draft.cardId != null) {
                    removed.add(draft.cardId);
                }
                continue;
            }
            if (front.isEmpty() || back.isEmpty()) {
                Toast.makeText(
                        requireContext(),
                        getString(R.string.toast_flashcard_card_incomplete, i + 1),
                        Toast.LENGTH_SHORT
                ).show();
                return;
            }
            cards.add(new FlashcardCreateViewModel.EditCard(
                    draft.cardId,
                    front,
                    back,
                    draft.frontData,
                    draft.backData,
                    draft.deleteFront,
                    draft.deleteBack
            ));
        }

        binding.btnFlashcardSave.setEnabled(false);
        String description = binding.etFlashcardDescription.getText().toString().trim();
        viewModel.update(editSetId, name, description, visibility(), cards, removed);
    }

    /** null (khong doi) khi dang sua ma chua biet visibility that cua bo the. */
    @androidx.annotation.Nullable
    private String visibility() {
        if (editSetId != 0L && !visibilityKnown) {
            return null;
        }
        return binding.swFlashcardPublic.isChecked()
                ? FlashcardSetRemote.PUBLIC : FlashcardSetRemote.PRIVATE;
    }
}
