package com.doan.studyy.features.flashcard.data;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.FlashcardRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public abstract class FlashcardRepository extends BaseRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    // luồng nền dùng chung cho các thao tác đọc/ghi RoomDB
    protected static final ExecutorService DB_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "studyy-flashcard-db");
        thread.setDaemon(true);
        return thread;
    });

    // handler đẩy kết quả từ luồng nền về main thread
    protected static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    protected final Application application;
    // DAO truy cập các bảng flashcard trong StudyYDb
    protected final StudyYDb.FlashcardDao flashcardDao;

    public FlashcardRepository(@NonNull Application application) {
        super();
        this.application = application;
        this.flashcardDao = StudyYDb.getInstance(application).flashcardDao();
    }


    // ==================== LƯU TRỮ ẢNH CỤC BỘ (LOCAL IMAGE STORAGE) ====================

    // Lưu byte ảnh vào thư mục riêng của ứng dụng và trả về đường dẫn tuyệt đối
    @Nullable
    public String saveLocalImageFile(long cardId, @NonNull String side, @NonNull byte[] bytes) {
        File dir = new File(application.getFilesDir(), "flashcard_images");
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        File file = new File(dir, cardId + "_" + side + ".jpg");
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(bytes);
            out.flush();
            return file.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    // Xóa tệp ảnh cục bộ nếu tồn tại
    public void deleteLocalImageFile(@Nullable String path) {
        if (path == null || path.isEmpty()) {
            return;
        }
        File file = new File(path);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }


    // ==================== ĐỒNG BỘ CACHE ROOMDB (ROOMDB CACHE SYNC) ====================

    // Đồng bộ chi tiết bộ thẻ và danh sách thẻ từ server vào RoomDB, giữ lại trạng thái cục bộ
    public void cacheSetDetail(@NonNull FlashcardSetRemote remote) {
        StudyYDb.FlashcardSetEntity setEntity = new StudyYDb.FlashcardSetEntity(
                remote.getId(),
                remote.getName(),
                remote.getDescription(),
                remote.getVisibility(),
                remote.isOwner(),
                remote.getCardCount()
        );
        flashcardDao.upsertSet(setEntity);

        List<StudyYDb.FlashcardItem> existing = flashcardDao.getCardsBySetId(remote.getId());
        Map<Long, StudyYDb.FlashcardItem> existingMap = new HashMap<>();
        for (StudyYDb.FlashcardItem item : existing) {
            existingMap.put(item.cardId, item);
        }

        List<StudyYDb.FlashcardItem> updated = new ArrayList<>();
        Set<Long> remoteCardIds = new HashSet<>();
        for (FlashcardRemote card : remote.getCards()) {
            remoteCardIds.add(card.getId());
            StudyYDb.FlashcardItem old = existingMap.get(card.getId());
            String frontPath = (card.hasFrontImage() && old != null) ? old.frontImage : null;
            String backPath = (card.hasBackImage() && old != null) ? old.backImage : null;
            if (card.hasFrontImage() && (frontPath == null || !new File(frontPath).exists())) {
                frontPath = downloadAndSaveImage(card.getId(), "front");
            }
            if (card.hasBackImage() && (backPath == null || !new File(backPath).exists())) {
                backPath = downloadAndSaveImage(card.getId(), "back");
            }
            if (!card.hasFrontImage() && old != null) {
                deleteLocalImageFile(old.frontImage);
            }
            if (!card.hasBackImage() && old != null) {
                deleteLocalImageFile(old.backImage);
            }
            boolean isReview = old != null && old.isReview;
            updated.add(new StudyYDb.FlashcardItem(
                    card.getId(),
                    remote.getId(),
                    card.getTerm(),
                    card.getDefinition(),
                    frontPath,
                    backPath,
                    isReview
            ));
        }

        for (StudyYDb.FlashcardItem old : existing) {
            if (!remoteCardIds.contains(old.cardId)) {
                deleteLocalImageFile(old.frontImage);
                deleteLocalImageFile(old.backImage);
                flashcardDao.deleteCardById(old.cardId);
            }
        }
        flashcardDao.upsertCards(updated);
    }

    // Tải ảnh từ server về và lưu xuống thư mục cục bộ khi cache lần đầu
    @Nullable
    private String downloadAndSaveImage(long cardId, @NonNull String side) {
        try {
            byte[] data = ApiClient.get().api().flashcardImageBytes(cardId, side);
            if (data != null && data.length > 0) {
                return saveLocalImageFile(cardId, side, data);
            }
        } catch (RuntimeException ignored) {
            // Bỏ qua lỗi tải ảnh nền; giao diện vẫn hiển thị chữ bình thường.
        }
        return null;
    }
}
