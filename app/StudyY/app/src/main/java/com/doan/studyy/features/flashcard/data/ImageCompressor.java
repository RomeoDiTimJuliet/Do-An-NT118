package com.doan.studyy.features.flashcard.data;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Thu nho va nen anh nguoi dung chon thanh JPEG de gui len server.
 *
 * <p>Server nhan toi da 1 MB moi anh; o day nen xuong duoi {@link #MAX_BYTES}
 * va ha canh dai nhat xuong {@link #MAX_SIDE} px. Anh trong suot (PNG) duoc ve
 * len nen trang, anh chup bang may duoc xoay theo EXIF.
 */
public final class ImageCompressor {

    public static final int MAX_BYTES = 900 * 1024;
    static final int MAX_SIDE = 1280;

    private static final int[] QUALITIES = {85, 75, 65, 55, 45};

    private ImageCompressor() {
        throw new AssertionError("Khong tao instance cho ImageCompressor");
    }

    /**
     * He so thu nho khi doc anh (luy thua cua 2) sao cho canh dai nhat sau khi
     * doc van {@code >= maxSide}; phan con lai duoc thu nho chinh xac sau.
     */
    static int sampleSize(int width, int height, int maxSide) {
        int size = 1;
        int longest = Math.max(width, height);
        while (longest / (size * 2) >= maxSide) {
            size *= 2;
        }
        return size;
    }

    /** JPEG da nen, hoac null khi khong doc duoc anh hoac khong nen du nho. */
    @Nullable
    public static byte[] compress(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) {
                    return null;
                }
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE);

            Bitmap decoded;
            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) {
                    return null;
                }
                decoded = BitmapFactory.decodeStream(in, null, options);
            }
            if (decoded == null) {
                return null;
            }

            return encode(prepare(decoded, rotationDegrees(resolver, uri)));
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            return null;
        }
    }

    /**
     * Doc anh de hien thi/cat (thu nho canh dai nhat xuong {@link #MAX_SIDE}, xoay theo EXIF),
     * chua nen. Null khi khong doc duoc.
     */
    @Nullable
    public static Bitmap decode(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) {
                    return null;
                }
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_SIDE);
            Bitmap decoded;
            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) {
                    return null;
                }
                decoded = BitmapFactory.decodeStream(in, null, options);
            }
            if (decoded == null) {
                return null;
            }

            int degrees = rotationDegrees(resolver, uri);
            float scale = Math.min(1f, (float) MAX_SIDE / Math.max(decoded.getWidth(), decoded.getHeight()));
            if (degrees == 0 && scale >= 1f) {
                return decoded;
            }
            Matrix matrix = new Matrix();
            matrix.postScale(scale, scale);
            matrix.postRotate(degrees);
            return Bitmap.createBitmap(
                    decoded, 0, 0, decoded.getWidth(), decoded.getHeight(), matrix, true);
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            return null;
        }
    }

    /** Nen mot bitmap da co san (vi du anh vua cat) thanh JPEG; null khi khong nen du nho. */
    @Nullable
    public static byte[] compress(@NonNull Bitmap bitmap) {
        try {
            return encode(prepare(bitmap, 0));
        } catch (RuntimeException | OutOfMemoryError e) {
            return null;
        }
    }

    @NonNull
    private static Bitmap prepare(@NonNull Bitmap source, int degrees) {
        float scale = Math.min(1f, (float) MAX_SIDE / Math.max(source.getWidth(), source.getHeight()));

        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        if (degrees != 0) {
            matrix.postRotate(degrees);
        }

        Bitmap transformed = Bitmap.createBitmap(
                source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);

        Bitmap result = Bitmap.createBitmap(
                transformed.getWidth(), transformed.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        canvas.drawColor(Color.WHITE);
        canvas.drawBitmap(transformed, 0, 0, null);
        return result;
    }

    @Nullable
    private static byte[] encode(@NonNull Bitmap bitmap) {
        for (int quality : QUALITIES) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)) {
                return null;
            }
            if (out.size() <= MAX_BYTES) {
                return out.toByteArray();
            }
        }
        return null;
    }

    private static int rotationDegrees(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                return 0;
            }
            int orientation = new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return 90;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return 180;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return 270;
                default:
                    return 0;
            }
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }
}
