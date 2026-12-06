package com.doan.studyy.features.flashcard.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.FlashcardSetRemote;
import com.doan.studyy.features.flashcard.data.FlashcardImportRepository;

/** Trạng thái màn nhập tệp flashcard. */
public class FlashcardImportViewModel extends FlashcardViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private final FlashcardImportRepository repository;
    private final MutableLiveData<Resource<FlashcardSetRemote>> saveState = new MutableLiveData<>();

    public FlashcardImportViewModel(@NonNull Application application) {
        super(application);
        repository = new FlashcardImportRepository(application);
    }


    // ==================== QUẢN LÝ TRẠNG THÁI NHẬP TỆP ====================

    @NonNull
    public LiveData<Resource<FlashcardSetRemote>> getSaveState() {
        return saveState;
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    /** Nhập từ nội dung tệp (.txt, .md, .csv) lên server và lưu cache vào RoomDB. */
    public void importFile(
            @NonNull String filename,
            @Nullable String name,
            @NonNull byte[] content
    ) {
        execute(repository.importFile(filename, name, content), saveState);
    }
}
