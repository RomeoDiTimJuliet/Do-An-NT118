package com.doan.studyy.features.auth.data;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.R;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.pref.SessionManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tải và hiển thị ảnh đại diện từ {@code GET /users/{id}/avatar} (cần token).
 *
 * <p>Ảnh chỉ để trang trí nên mọi lỗi (mạng, 404, ảnh hỏng) đều rơi về chữ cái đầu, không báo lỗi.
 * Ảnh của chính mình cache theo phiên bản; ảnh người khác cache có thời hạn (xem
 * {@link AvatarCacheRules}).
 */
public final class AvatarLoader {

    private static final int MAX_SIDE = 256;

    private static final ExecutorService IO = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final class Entry {
        @Nullable final Bitmap bitmap;
        final long storedAt;

        Entry(@Nullable Bitmap bitmap, long storedAt) {
            this.bitmap = bitmap;
            this.storedAt = storedAt;
        }
    }

    private static final LruCache<String, Entry> CACHE = new LruCache<String, Entry>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(@NonNull String key, @NonNull Entry value) {
            return value.bitmap == null ? 1 : value.bitmap.getByteCount();
        }
    };

    private AvatarLoader() {
        throw new AssertionError("Khong tao instance cho AvatarLoader");
    }

    /**
     * Hiện ảnh của {@code userId} vào {@code image}; trong lúc chờ hoặc khi không có ảnh thì
     * hiện {@code initials}. An toàn khi view được tái sử dụng (RecyclerView, ô cuộc gọi).
     */
    public static void bind(@Nullable ImageView image, @Nullable View initials, long userId) {
        if (image == null) {
            return;
        }
        makeRound(image);
        SessionManager session = SessionManager.get();
        boolean self = userId > 0L && userId == session.getUserId();
        long version = self ? session.getUserAvatarVersion() : 0L;
        final String token = userId + ":" + version;

        if (token.equals(image.getTag(R.id.iv_avatar_image)) && image.getVisibility() == View.VISIBLE) {
            return;
        }
        image.setTag(R.id.iv_avatar_image, token);
        showInitials(image, initials);
        // Mình chưa có ảnh tải lên thì khỏi hỏi server.
        if (userId <= 0L || (self && version <= 0L)) {
            return;
        }

        load(userId, version, bitmap -> {
            if (!token.equals(image.getTag(R.id.iv_avatar_image))) {
                return; // view đã được dùng cho người khác
            }
            if (bitmap == null) {
                showInitials(image, initials);
                return;
            }
            image.setImageBitmap(bitmap);
            image.setVisibility(View.VISIBLE);
            if (initials != null) {
                initials.setVisibility(View.GONE);
            }
        });
    }

    /** Outline hình tròn theo kích thước hiện tại của view (đường kính = cạnh ngắn). */
    private static final ViewOutlineProvider OVAL = new ViewOutlineProvider() {
        @Override
        public void getOutline(View view, Outline outline) {
            int size = Math.min(view.getWidth(), view.getHeight());
            int dx = (view.getWidth() - size) / 2;
            int dy = (view.getHeight() - size) / 2;
            outline.setOval(dx, dy, dx + size, dy + size);
        }
    };

    /**
     * Luôn cắt ảnh theo hình tròn, bất kể nền của khung chứa. Trước đây chỉ dựa vào
     * {@code clipToOutline} của khung cha có nền vector (không có outline) nên ảnh hiện vuông.
     */
    private static void makeRound(@NonNull ImageView image) {
        image.setOutlineProvider(OVAL);
        image.setClipToOutline(true);
    }

    private static void showInitials(@NonNull ImageView image, @Nullable View initials) {
        image.setVisibility(View.GONE);
        if (initials != null) {
            initials.setVisibility(View.VISIBLE);
        }
    }

    private interface Callback {
        void onLoaded(@Nullable Bitmap bitmap);
    }

    private static void load(long userId, long version, @NonNull Callback callback) {
        final String key = AvatarCacheRules.key(userId, version);
        Entry cached = CACHE.get(key);
        if (cached != null && AvatarCacheRules.fresh(version, cached.storedAt, System.currentTimeMillis())) {
            callback.onLoaded(cached.bitmap);
            return;
        }
        IO.execute(() -> {
            Bitmap bitmap = null;
            try {
                byte[] data = ApiClient.get().api().avatarBytes(userId);
                if (data != null) {
                    bitmap = decode(data);
                }
            } catch (RuntimeException | OutOfMemoryError ignored) {
                bitmap = null;
            }
            // Ảnh có phiên bản mà tải hỏng (mạng thoáng qua) thì không nhớ "không có ảnh".
            if (bitmap != null || version <= 0L) {
                CACHE.put(key, new Entry(bitmap, System.currentTimeMillis()));
            }
            final Bitmap result = bitmap;
            MAIN.post(() -> callback.onLoaded(result));
        });
    }

    @Nullable
    private static Bitmap decode(@NonNull byte[] data) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        int sample = 1;
        int longest = Math.max(bounds.outWidth, bounds.outHeight);
        while (longest / (sample * 2) >= MAX_SIDE) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        return BitmapFactory.decodeByteArray(data, 0, data.length, options);
    }

    /** Quên hết ảnh đã nhớ (đăng xuất, đổi tài khoản). */
    public static void clear() {
        CACHE.evictAll();
    }
}
