package com.doan.studyy.features.flashcard.data;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiClient;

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

    /** Bo anh da luu dem cua mot mat the, goi sau khi anh tren server doi hoac bi xoa. */
    public static void evict(long cardId, @NonNull String side) {
        CACHE.remove(cardId + "/" + side);
    }

    public static void clear() {
        CACHE.evictAll();
    }
}
