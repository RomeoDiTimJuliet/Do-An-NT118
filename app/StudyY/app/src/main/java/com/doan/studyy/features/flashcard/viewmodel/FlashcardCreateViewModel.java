package com.doan.studyy.features.flashcard.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.core.network.body.FlashcardSetBody;
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.features.flashcard.data.FlashcardCreateRepository;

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
