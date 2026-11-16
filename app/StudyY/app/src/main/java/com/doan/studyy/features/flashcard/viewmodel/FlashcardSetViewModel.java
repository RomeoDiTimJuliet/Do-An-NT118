package com.doan.studyy.features.flashcard.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.FlashcardResultBody;
import com.doan.studyy.data.model.FlashcardResultRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.data.model.FlashcardStats;
import com.doan.studyy.features.flashcard.data.FlashcardSetRepository;

import java.util.List;

/** Trang thai mot bo the: noi dung cac the, ket qua hoc va thong ke. */
public class FlashcardSetViewModel extends FlashcardViewModel {

    private final FlashcardSetRepository repository = new FlashcardSetRepository();

    private final MutableLiveData<Resource<FlashcardSetRemote>> set = new MutableLiveData<>();
    private final MutableLiveData<Resource<FlashcardResultRemote>> result = new MutableLiveData<>();
    private final MutableLiveData<Resource<FlashcardStats>> stats = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> deleteState = new MutableLiveData<>();

    public FlashcardSetViewModel() {
        super();
    }

    @NonNull
    public LiveData<Resource<FlashcardSetRemote>> getSet() {
        return set;
    }

    @NonNull
    public LiveData<Resource<FlashcardResultRemote>> getResult() {
        return result;
    }

    @NonNull
    public LiveData<Resource<FlashcardStats>> getStats() {
        return stats;
    }

    @NonNull
    public LiveData<Resource<Void>> getDeleteState() {
        return deleteState;
    }

    public void load(long id) {
        execute(repository.get(id), set);
    }

    public void loadStats(long id) {
        execute(repository.stats(id), stats);
    }

    public void delete(long id) {
        execute(repository.delete(id), deleteState);
    }

    /** Ghi ket qua mot luot hoc: the da thuoc, the can on lai, thoi gian (giay). */
    public void finishRun(
            long id,
            @NonNull List<Long> mastered,
            @NonNull List<Long> review,
            long durationSeconds,
            @Nullable Long studySessionId
    ) {
        execute(
                repository.recordResult(
                        id,
                        new FlashcardResultBody(mastered, review, durationSeconds, studySessionId)),
                result
        );
    }
}
