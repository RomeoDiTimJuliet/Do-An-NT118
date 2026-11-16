package com.doan.studyy.features.flashcard.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.body.FlashcardResultBody;
import com.doan.studyy.data.model.FlashcardResultRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.data.model.FlashcardStats;

/** Nguon du lieu mot bo the: chi tiet, xoa, ghi ket qua hoc va thong ke. */
public class FlashcardSetRepository extends FlashcardRepository {

    public FlashcardSetRepository() {
        super();
    }

    @NonNull
    public ApiCall<FlashcardSetRemote> get(long id) {
        return ApiClient.get().api().flashcardSet(id);
    }

    @NonNull
    public ApiCall<Void> delete(long id) {
        return ApiClient.get().api().deleteFlashcardSet(id);
    }

    @NonNull
    public ApiCall<FlashcardResultRemote> recordResult(
            long id,
            @NonNull FlashcardResultBody body
    ) {
        return ApiClient.get().api().recordFlashcardResult(id, body);
    }

    @NonNull
    public ApiCall<FlashcardStats> stats(long id) {
        return ApiClient.get().api().flashcardStats(id);
    }
}
