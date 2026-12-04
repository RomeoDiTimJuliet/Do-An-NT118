package com.doan.studyy.features.flashcard.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.FlashcardFolderRemote;
import com.doan.studyy.data.model.FlashcardPage;
import com.doan.studyy.data.model.FlashcardSetRemote;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Nguồn dữ liệu thư viện flashcard: kết hợp RoomDB và server API. */
public class FlashcardBaseRepository extends FlashcardRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public FlashcardBaseRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    // Đọc danh sách bộ thẻ đã lưu trong RoomDB theo từ khóa, phạm vi và thứ tự sắp xếp
    public void loadCachedSets(
            @Nullable String query,
            boolean ownerOnly,
            @NonNull String sort,
            @NonNull Consumer<List<StudyYDb.FlashcardSetEntity>> callback
    ) {
        DB_EXECUTOR.execute(() -> {
            List<StudyYDb.FlashcardSetEntity> cached = flashcardDao.querySets(query, ownerOnly, sort);
            MAIN_HANDLER.post(() -> callback.accept(cached));
        });
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    // Lấy danh sách bộ thẻ từ server và cập nhật lại cache trong RoomDB
    @NonNull
    public ApiCall<FlashcardPage> sets(
            @Nullable String query,
            @NonNull String scope,
            @NonNull String sort,
            int page,
            int size
    ) {
        return ApiClient.get().api().flashcardSets(query, scope, sort, page, size)
                .andThen(result -> {
                    if (result == null) {
                        return;
                    }
                    List<StudyYDb.FlashcardSetEntity> entities = new ArrayList<>();
                    for (FlashcardSetRemote remote : result.getItems()) {
                        entities.add(new StudyYDb.FlashcardSetEntity(
                                remote.getId(),
                                remote.getName(),
                                remote.getDescription(),
                                remote.getVisibility(),
                                remote.isOwner(),
                                remote.getCardCount()
                        ));
                    }
                    flashcardDao.upsertSets(entities);
                });
    }

    // Xóa bộ thẻ trên server, dọn tệp ảnh cục bộ và xóa bản ghi trong RoomDB
    @NonNull
    public ApiCall<Void> delete(long id) {
        return ApiClient.get().api().deleteFlashcardSet(id)
                .andThen(ignored -> {
                    List<StudyYDb.FlashcardItem> cards = flashcardDao.getCardsBySetId(id);
                    for (StudyYDb.FlashcardItem card : cards) {
                        deleteLocalImageFile(card.frontImage);
                        deleteLocalImageFile(card.backImage);
                    }
                    flashcardDao.deleteSetById(id);
                });
    }
}
