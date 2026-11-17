package com.doan.studyy.features.flashcard.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.core.network.body.FlashcardSetBody;
import com.doan.studyy.core.network.body.FlashcardSetUpdateBody;
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;

/** Nguon du lieu man tao bo the: tao tu danh sach the hoac nhap tu tep. */
public class FlashcardCreateRepository extends FlashcardRepository {

    public FlashcardCreateRepository() {
        super();
    }

    @NonNull
    public ApiCall<FlashcardSetRemote> create(@NonNull FlashcardSetBody body) {
        return ApiClient.get().api().createFlashcardSet(body);
    }

    @NonNull
    public ApiCall<FlashcardSetRemote> importFile(
            @NonNull String filename,
            @Nullable String name,
            @NonNull byte[] content
    ) {
        return ApiClient.get().api().importFlashcardSet(filename, name, content);
    }

    @NonNull
    public ApiCall<FlashcardSetRemote> updateSet(long id, @NonNull FlashcardSetUpdateBody body) {
        return ApiClient.get().api().updateFlashcardSet(id, body);
    }

    @NonNull
    public ApiCall<FlashcardRemote> addCard(long setId, @NonNull FlashcardInputBody body) {
        return ApiClient.get().api().addFlashcard(setId, body);
    }

    @NonNull
    public ApiCall<FlashcardRemote> updateCard(long id, @NonNull FlashcardInputBody body) {
        return ApiClient.get().api().updateFlashcard(id, body);
    }

    @NonNull
    public ApiCall<Void> deleteCard(long id) {
        return ApiClient.get().api().deleteFlashcard(id);
    }

    @NonNull
    public ApiCall<Void> deleteImage(long cardId, @NonNull String side) {
        return ApiClient.get().api().deleteFlashcardImage(cardId, side);
    }

    /** {@code side}: {@code front} hoac {@code back}; {@code jpeg} la anh da nen. */
    @NonNull
    public ApiCall<Void> putImage(long cardId, @NonNull String side, @NonNull byte[] jpeg) {
        return ApiClient.get().api().putFlashcardImage(cardId, side, jpeg);
    }
}
