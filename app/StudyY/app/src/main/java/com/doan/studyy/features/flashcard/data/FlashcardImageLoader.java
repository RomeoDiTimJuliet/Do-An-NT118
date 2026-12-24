package com.doan.studyy.features.flashcard.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.db.StudyYDb;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tải ảnh mặt thẻ từ server (có token) và giữ vài ảnh gần đây trong bộ nhớ.
 *
 * <p>Ảnh chỉ để minh họa nên mọi lỗi (mạng, 404, ảnh hỏng) đều cho ra
 * {@code null} thay vì báo lỗi.
 */
public final class FlashcardImageLoader {

    /** Nhận ảnh trên main thread; {@code null} khi không tải được. */
    public interface Callback {
        void onLoaded(@Nullable Bitmap bitmap);
    }

    private static final ExecutorService IO = Executors.newFixedThreadPool(2);
    /** Tải trước ảnh các thẻ kế tiếp, tách riêng để không chặn ảnh của thẻ đang xem. */
    private static final ExecutorService PREFETCH = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final LruCache<String, Bitmap> CACHE =
            new LruCache<String, Bitmap>(16 * 1024 * 1024) {
                @Override
                protected int sizeOf(@NonNull String key, @NonNull Bitmap value) {
                    return value.getByteCount();
                }
            };

    private FlashcardImageLoader() {
        throw new AssertionError("Không tạo instance cho FlashcardImageLoader");
    }

    /** {@code side}: {@code front} hoặc {@code back}. */
    public static void load(long cardId, @NonNull String side, @NonNull Callback callback) {
        final String key = cardId + "/" + side;

        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            callback.onLoaded(cached);
            return;
        }

        IO.execute(() -> {
            Bitmap bitmap = null;
            try {
                byte[] data = ApiClient.get().api().flashcardImageBytes(cardId, side);
                if (data != null) {
                    bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
                }
            } catch (RuntimeException | OutOfMemoryError ignored) {
                bitmap = null;
            }

            if (bitmap != null) {
                CACHE.put(key, bitmap);
            }
            final Bitmap result = bitmap;
            MAIN.post(() -> callback.onLoaded(result));
        });
    }

    /** Đọc ảnh từ file cục bộ trước; nếu chưa có thì tải từ server, lưu file và cập nhật RoomDB. */
    public static void load(
            @NonNull Context context,
            long cardId,
            @NonNull String side,
            @Nullable String localPath,
            boolean hasRemoteImage,
            @NonNull Callback callback
    ) {
        final String key = cardId + "/" + side;
        final Context appContext = context.getApplicationContext();

        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            callback.onLoaded(cached);
            return;
        }

        IO.execute(() -> {
            Bitmap bitmap = fetch(appContext, cardId, side, localPath, hasRemoteImage);
            if (bitmap != null) {
                CACHE.put(key, bitmap);
            }
            final Bitmap result = bitmap;
            MAIN.post(() -> callback.onLoaded(result));
        });
    }

    /** Tải sẵn ảnh (về đĩa và bộ nhớ đệm) cho thẻ sắp học; không trả kết quả. */
    public static void prefetch(
            @NonNull Context context,
            long cardId,
            @NonNull String side,
            @Nullable String localPath
    ) {
        if (localPath == null || localPath.isEmpty()) {
            return;
        }
        final String key = cardId + "/" + side;
        if (CACHE.get(key) != null) {
            return;
        }
        final Context appContext = context.getApplicationContext();
        PREFETCH.execute(() -> {
            if (CACHE.get(key) != null) {
                return;
            }
            Bitmap bitmap = fetch(appContext, cardId, side, localPath, true);
            if (bitmap != null) {
                CACHE.put(key, bitmap);
            }
        });
    }

    @Nullable
    private static Bitmap fetch(
            @NonNull Context appContext,
            long cardId,
            @NonNull String side,
            @Nullable String localPath,
            boolean hasRemoteImage
    ) {
        Bitmap bitmap = null;
        if (localPath != null && !localPath.isEmpty()) {
            File localFile = new File(localPath);
            if (localFile.exists()) {
                try {
                    bitmap = BitmapFactory.decodeFile(localPath);
                } catch (RuntimeException | OutOfMemoryError ignored) {
                    bitmap = null;
                }
            }
        }

        if (bitmap == null && (hasRemoteImage || (localPath != null && !localPath.isEmpty()))) {
            try {
                byte[] data = ApiClient.get().api().flashcardImageBytes(cardId, side);
                if (data != null) {
                    bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
                    if (bitmap != null) {
                        String savedPath = saveToDisk(appContext, cardId, side, data);
                        if (savedPath != null) {
                            StudyYDb.FlashcardDao dao = StudyYDb.getInstance(appContext).flashcardDao();
                            if ("front".equals(side)) {
                                dao.updateFrontImage(cardId, savedPath);
                            } else {
                                dao.updateBackImage(cardId, savedPath);
                            }
                        }
                    }
                }
            } catch (RuntimeException | OutOfMemoryError ignored) {
                bitmap = null;
            }
        }
        return bitmap;
    }

    @Nullable
    private static String saveToDisk(
            @NonNull Context context,
            long cardId,
            @NonNull String side,
            @NonNull byte[] bytes
    ) {
        File dir = new File(context.getFilesDir(), "flashcard_images");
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

    /** Bỏ ảnh đã lưu đệm của một mặt thẻ, gọi sau khi ảnh trên server đổi hoặc bị xóa. */
    public static void evict(long cardId, @NonNull String side) {
        CACHE.remove(cardId + "/" + side);
    }

    public static void clear() {
        CACHE.evictAll();
    }
}
