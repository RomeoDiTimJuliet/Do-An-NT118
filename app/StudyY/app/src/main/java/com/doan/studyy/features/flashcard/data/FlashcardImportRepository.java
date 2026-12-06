package com.doan.studyy.features.flashcard.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.model.FlashcardSetRemote;

/** Nguồn dữ liệu màn nhập tệp flashcard: gửi tệp lên server và lưu cache RoomDB. */
public class FlashcardImportRepository extends FlashcardRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public FlashcardImportRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== NHẬP TỆP & ĐỒNG BỘ ROOMDB ====================

    // Gửi nội dung tệp lên server để tạo bộ thẻ mới và lưu kết quả vào RoomDB
    @NonNull
    public ApiCall<FlashcardSetRemote> importFile(
            @NonNull String filename,
            @Nullable String name,
            @NonNull byte[] content
    ) {
        return ApiClient.get().api().importFlashcardSet(filename, name, content)
                .andThen(remote -> {
                    if (remote != null) {
                        cacheSetDetail(remote);
                    }
                });
    }
}
