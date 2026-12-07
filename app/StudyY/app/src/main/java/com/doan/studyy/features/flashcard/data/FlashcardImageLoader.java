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
 * Tai anh mat the tu server (co token) va giu vai anh gan day trong bo nho.
 *
 * <p>Anh chi de minh hoa nen moi loi (mang, 404, anh hong) deu cho ra
 * {@code null} thay vi bao loi.
 */
public final class FlashcardImageLoader {

    /** Nhan anh tren main thread; {@code null} khi khong tai duoc. */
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
        throw new AssertionError("Khong tao instance cho FlashcardImageLoader");
    }

    /** {@code side}: {@code front} hoac {@code back}. */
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

    /** Doc anh tu file cuc bo truoc; neu chua co thi tai tu server, luu file va cap nhat RoomDB. */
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

    /** Bo anh da luu dem cua mot mat the, goi sau khi anh tren server doi hoac bi xoa. */
    public static void evict(long cardId, @NonNull String side) {
        CACHE.remove(cardId + "/" + side);
    }

    public static void clear() {
        CACHE.evictAll();
    }
}
