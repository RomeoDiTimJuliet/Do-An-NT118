package com.doan.studyy.features.flashcard.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.core.network.body.FlashcardSetBody;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.features.flashcard.data.FlashcardCreateRepository;

import java.util.List;

/** Trang thai man tao bo the (nhap tay hoac nhap tu tep). */
public class FlashcardCreateViewModel extends FlashcardViewModel {

    private final FlashcardCreateRepository repository = new FlashcardCreateRepository();

    private final MutableLiveData<Resource<FlashcardSetRemote>> saveState = new MutableLiveData<>();

    public FlashcardCreateViewModel() {
        super();
    }

    @NonNull
    public LiveData<Resource<FlashcardSetRemote>> getSaveState() {
        return saveState;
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
}
