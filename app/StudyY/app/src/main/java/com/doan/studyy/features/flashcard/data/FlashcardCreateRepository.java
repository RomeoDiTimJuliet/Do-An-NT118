package com.doan.studyy.features.flashcard.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.body.FlashcardInputBody;
import com.doan.studyy.core.network.body.FlashcardSetBody;
import com.doan.studyy.core.network.body.FlashcardSetUpdateBody;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;

import java.util.List;
import java.util.function.BiConsumer;

/** Nguồn dữ liệu màn tạo / sửa bộ thẻ: kết hợp server API và RoomDB cache. */
public class FlashcardCreateRepository extends FlashcardRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public FlashcardCreateRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    // Nạp thông tin bộ thẻ và danh sách thẻ đã cache trong RoomDB để hiển thị ngay khi mở màn sửa
    public void loadCachedSet(
            long setId,
            @NonNull BiConsumer<StudyYDb.FlashcardSetEntity, List<StudyYDb.FlashcardItem>> callback
    ) {
        DB_EXECUTOR.execute(() -> {
            StudyYDb.FlashcardSetEntity set = flashcardDao.getSetById(setId);
            List<StudyYDb.FlashcardItem> cards = flashcardDao.getCardsBySetId(setId);
            MAIN_HANDLER.post(() -> callback.accept(set, cards));
        });
    }


    // ==================== GỌI SERVER API (CREATE / EDIT / IMAGE) ====================

    // Lấy chi tiết bộ thẻ từ server và đồng bộ lại RoomDB
    @NonNull
    public ApiCall<FlashcardSetRemote> getSet(long id) {
        return ApiClient.get().api().flashcardSet(id)
                .andThen(remote -> {
                    if (remote != null) {
                        cacheSetDetail(remote);
                    }
                });
    }

    // Tạo bộ thẻ mới trên server và lưu vào RoomDB
    @NonNull
    public ApiCall<FlashcardSetRemote> create(@NonNull FlashcardSetBody body) {
        return ApiClient.get().api().createFlashcardSet(body)
                .andThen(remote -> {
                    if (remote != null) {
                        cacheSetDetail(remote);
                    }
                });
    }

    // Cập nhật thông tin tên/mô tả bộ thẻ lên server
    @NonNull
    public ApiCall<FlashcardSetRemote> updateSet(long id, @NonNull FlashcardSetUpdateBody body) {
        return ApiClient.get().api().updateFlashcardSet(id, body);
    }

    // Thêm một thẻ mới vào bộ thẻ trên server
    @NonNull
    public ApiCall<FlashcardRemote> addCard(long setId, @NonNull FlashcardInputBody body) {
        return ApiClient.get().api().addFlashcard(setId, body);
    }

    // Cập nhật nội dung thẻ đã có lên server
    @NonNull
    public ApiCall<FlashcardRemote> updateCard(long id, @NonNull FlashcardInputBody body) {
        return ApiClient.get().api().updateFlashcard(id, body);
    }

    // Xóa một thẻ trên server
    @NonNull
    public ApiCall<Void> deleteCard(long id) {
        return ApiClient.get().api().deleteFlashcard(id);
    }

    // Xóa ảnh của một mặt thẻ trên server
    @NonNull
    public ApiCall<Void> deleteImage(long cardId, @NonNull String side) {
        return ApiClient.get().api().deleteFlashcardImage(cardId, side);
    }

    /** Tải ảnh đã nén lên server; {@code side}: {@code front} hoặc {@code back}. */
    @NonNull
    public ApiCall<Void> putImage(long cardId, @NonNull String side, @NonNull byte[] jpeg) {
        return ApiClient.get().api().putFlashcardImage(cardId, side, jpeg);
    }


    // ==================== CẬP NHẬT CACHE ROOMDB ====================

    // Lưu ảnh đã tải lên vào tệp cục bộ và cập nhật đường dẫn trong RoomDB
    public void cacheUploadedImage(long cardId, @NonNull String side, @NonNull byte[] jpeg) {
        String path = saveLocalImageFile(cardId, side, jpeg);
        if (path != null) {
            if ("front".equals(side)) {
                flashcardDao.updateFrontImage(cardId, path);
            } else {
                flashcardDao.updateBackImage(cardId, path);
            }
        }
    }

    // Xóa tệp ảnh cục bộ và xóa đường dẫn ảnh trong RoomDB
    public void cacheDeletedImage(long cardId, @NonNull String side) {
        StudyYDb.FlashcardItem existing = flashcardDao.getCardById(cardId);
        if (existing != null) {
            deleteLocalImageFile("front".equals(side) ? existing.frontImage : existing.backImage);
        }
        if ("front".equals(side)) {
            flashcardDao.updateFrontImage(cardId, null);
        } else {
            flashcardDao.updateBackImage(cardId, null);
        }
    }

    // Cập nhật thông tin bộ thẻ đã sửa vào RoomDB
    public void cacheUpdatedSet(
            long setId,
            @NonNull String name,
            @Nullable String description,
            @Nullable String visibility,
            int cardCount
    ) {
        StudyYDb.FlashcardSetEntity existing = flashcardDao.getSetById(setId);
        boolean owner = existing == null || existing.isOwner;
        if (visibility == null) {
            visibility = existing != null && existing.visibility != null
                    ? existing.visibility : FlashcardSetRemote.PUBLIC;
        }
        flashcardDao.upsertSet(new StudyYDb.FlashcardSetEntity(
                setId, name, description, visibility, owner, cardCount
        ));
    }

    // Xóa thẻ và ảnh cục bộ tương ứng khỏi RoomDB
    public void cacheDeletedCard(long cardId) {
        StudyYDb.FlashcardItem existing = flashcardDao.getCardById(cardId);
        if (existing != null) {
            deleteLocalImageFile(existing.frontImage);
            deleteLocalImageFile(existing.backImage);
        }
        flashcardDao.deleteCardById(cardId);
    }

    // Lưu hoặc cập nhật một thẻ vào RoomDB, giữ nguyên đường dẫn ảnh và trạng thái ôn lại
    public void cacheUpsertedCard(
            long cardId,
            long setId,
            @NonNull String term,
            @NonNull String definition
    ) {
        StudyYDb.FlashcardItem existing = flashcardDao.getCardById(cardId);
        String frontPath = existing != null ? existing.frontImage : null;
        String backPath = existing != null ? existing.backImage : null;
        boolean isReview = existing != null && existing.isReview;
        flashcardDao.upsertCard(new StudyYDb.FlashcardItem(
                cardId, setId, term, definition, frontPath, backPath, isReview
        ));
    }
}
