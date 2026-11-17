package com.doan.studyy.features.flashcard.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.core.network.body.FlashcardSetBody;
import com.doan.studyy.core.network.body.FlashcardSetUpdateBody;
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.features.flashcard.data.FlashcardCreateRepository;
import com.doan.studyy.features.flashcard.data.FlashcardImageLoader;

import java.util.List;

/** Trang thai man tao bo the (nhap tay hoac nhap tu tep). */
public class FlashcardCreateViewModel extends FlashcardViewModel {

    /** Mot anh can gui sau khi bo da duoc tao. */
    public static final class PendingImage {
        /** Vi tri cua the trong danh sach da gui khi tao bo. */
        public final int cardIndex;
        public final boolean front;
        @NonNull
        public final byte[] data;

        public PendingImage(int cardIndex, boolean front, @NonNull byte[] data) {
            this.cardIndex = cardIndex;
            this.front = front;
            this.data = data;
        }
    }

    private final FlashcardCreateRepository repository = new FlashcardCreateRepository();

    private final MutableLiveData<Resource<FlashcardSetRemote>> saveState = new MutableLiveData<>();

    /** So anh gui that bai sau lan tai len gan nhat; null khi chua co ket qua. */
    private final MutableLiveData<Integer> imageFailures = new MutableLiveData<>();

    public FlashcardCreateViewModel() {
        super();
    }

    @NonNull
    public LiveData<Resource<FlashcardSetRemote>> getSaveState() {
        return saveState;
    }

    @NonNull
    public LiveData<Integer> getImageFailures() {
        return imageFailures;
    }

    public void clearImageResult() {
        imageFailures.setValue(null);
    }

    /** {@code visibility}: {@code PRIVATE} hoac {@code PUBLIC}; null thi server dung PRIVATE. */
    public void create(
            @NonNull String name,
            @Nullable String description,
            @Nullable String visibility,
            @NonNull List<FlashcardInputBody> cards
    ) {
        execute(
                repository.create(new FlashcardSetBody(name, description, visibility, null, cards)),
                saveState
        );
    }

    /** Nhap tu noi dung tep ({@code .txt}, {@code .md}, {@code .csv}); {@code name} null thi lay ten tep. */
    public void importFile(
            @NonNull String filename,
            @Nullable String name,
            @NonNull byte[] content
    ) {
        execute(repository.importFile(filename, name, content), saveState);
    }

    /** Mot the khi sua bo: {@code cardId == null} la the moi them. */
    public static final class EditCard {
        @Nullable
        public final Long cardId;
        @NonNull
        public final String term;
        @NonNull
        public final String definition;
        @Nullable
        public final byte[] frontImage;
        @Nullable
        public final byte[] backImage;
        /** Xoa anh dang luu tren server (chi ap dung khi khong co anh moi cho mat do). */
        public final boolean deleteFront;
        public final boolean deleteBack;

        public EditCard(
                @Nullable Long cardId,
                @NonNull String term,
                @NonNull String definition,
                @Nullable byte[] frontImage,
                @Nullable byte[] backImage,
                boolean deleteFront,
                boolean deleteBack
        ) {
            this.cardId = cardId;
            this.term = term;
            this.definition = definition;
            this.frontImage = frontImage;
            this.backImage = backImage;
            this.deleteFront = deleteFront;
            this.deleteBack = deleteBack;
        }
    }

    /** Ket qua sua bo: {@code errorMessage == null} la thanh cong. */
    public static final class EditOutcome {
        @Nullable
        public final String errorMessage;
        public final int failedImages;

        EditOutcome(@Nullable String errorMessage, int failedImages) {
            this.errorMessage = errorMessage;
            this.failedImages = failedImages;
        }
    }

    private final MutableLiveData<EditOutcome> editOutcome = new MutableLiveData<>();

    @NonNull
    public LiveData<EditOutcome> getEditOutcome() {
        return editOutcome;
    }

    public void clearEditOutcome() {
        editOutcome.setValue(null);
    }

    /**
     * Luu thay doi mot bo: sua ten/mo ta, xoa cac the da bo, sua the cu, them the moi,
     * roi gui cac anh moi chon. Chay tuan tu tren luong nen.
     */
    public void update(
            long setId,
            @NonNull String name,
            @NonNull String description,
            @NonNull List<EditCard> cards,
            @NonNull List<Long> removedCardIds
    ) {
        new Thread(() -> {
            int failedImages = 0;
            try {
                repository.updateSet(setId,
                        new FlashcardSetUpdateBody(name, description, null, null)).execute();

                for (Long id : removedCardIds) {
                    try {
                        repository.deleteCard(id).execute();
                    } catch (ApiException e) {
                        // The co the da bi xoa o lan luu truoc.
                    }
                }

                for (EditCard card : cards) {
                    FlashcardInputBody body = new FlashcardInputBody(card.term, card.definition);
                    long cardId;
                    if (card.cardId == null) {
                        cardId = repository.addCard(setId, body).execute().getId();
                    } else {
                        repository.updateCard(card.cardId, body).execute();
                        cardId = card.cardId;
                    }
                    failedImages += syncImage(cardId, "front", card.frontImage, card.deleteFront);
                    failedImages += syncImage(cardId, "back", card.backImage, card.deleteBack);
                }
                editOutcome.postValue(new EditOutcome(null, failedImages));
            } catch (ApiException e) {
                editOutcome.postValue(new EditOutcome(e.getUserMessage(), failedImages));
            } catch (RuntimeException e) {
                editOutcome.postValue(new EditOutcome("Không lưu được thay đổi", failedImages));
            }
        }, "flashcard-edit").start();
    }

    /** @return 1 neu that bai, 0 neu thanh cong hoac khong co thay doi. */
    private int syncImage(long cardId, @NonNull String side, @Nullable byte[] data, boolean delete) {
        if (data == null && !delete) {
            return 0;
        }
        try {
            if (data != null) {
                repository.putImage(cardId, side, data).execute();
            } else {
                repository.deleteImage(cardId, side).execute();
            }
            FlashcardImageLoader.evict(cardId, side);
            return 0;
        } catch (ApiException | RuntimeException e) {
            return 1;
        }
    }

    /**
     * Gui lan luot cac anh len cac the vua tao (the thu i cua {@code cards} ung
     * voi {@code cardIndex == i}), roi dat so anh loi vao {@link #getImageFailures()}.
     */
    public void uploadImages(
            @NonNull List<FlashcardRemote> cards,
            @NonNull List<PendingImage> images
    ) {
        new Thread(() -> {
            int failed = 0;
            for (PendingImage image : images) {
                if (image.cardIndex < 0 || image.cardIndex >= cards.size()) {
                    failed++;
                    continue;
                }
                long cardId = cards.get(image.cardIndex).getId();
                try {
                    repository.putImage(cardId, image.front ? "front" : "back", image.data).execute();
                } catch (ApiException | RuntimeException e) {
                    failed++;
                }
            }
            imageFailures.postValue(failed);
        }, "flashcard-image-upload").start();
    }
}
