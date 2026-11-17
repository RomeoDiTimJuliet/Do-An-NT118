package com.doan.studyy.features.flashcard.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.model.FlashcardFolderRemote;
import com.doan.studyy.data.model.FlashcardPage;

import java.util.List;

/** Nguon du lieu thu vien flashcard: goi {@code /flashcards/sets} va {@code /flashcards/folders}. */
public class FlashcardLibRepository extends FlashcardRepository {

    public FlashcardLibRepository() {
        super();
    }

    @NonNull
    public ApiCall<FlashcardPage> sets(
            @Nullable String query,
            @NonNull String scope,
            @NonNull String sort,
            int page,
            int size
    ) {
        return ApiClient.get().api().flashcardSets(query, scope, sort, page, size);
    }

    @NonNull
    public ApiCall<Void> delete(long id) {
        return ApiClient.get().api().deleteFlashcardSet(id);
    }

    @NonNull
    public ApiCall<List<FlashcardFolderRemote>> folders() {
        return ApiClient.get().api().flashcardFolders();
    }
}
