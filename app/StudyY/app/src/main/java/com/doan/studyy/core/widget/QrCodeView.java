package com.doan.studyy.core.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.EnumMap;
import java.util.Map;

/**
 * Ve ma QR tu mot chuoi (vi du {@code otpauth://totp/...}).
 *
 * <p>Dung ZXing {@code core} (khong can Activity camera): chi encode, khong
 * decode. Ma duoc ve mot lan khi {@link #setContent(String)} duoc goi, va giu
 * nguyen do phan giai that cua bitmap de khong bi mo khi phong to.
 */
public final class QrCodeView extends AppCompatImageView {

    private static final int DEFAULT_SIZE_PX = 512;

    private static final int MARGIN_MODULES = 1;

    @Nullable
    private String content;

    public QrCodeView(@NonNull Context context) {
        super(context);
    }

    public QrCodeView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public QrCodeView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    /**
     * Dat noi dung can ma hoa. {@code null} hoac rong se xoa anh.
     *
     * <p>Khong ve lai khi noi dung khong doi — tranh cap phat bitmap moi moi lan
     * Fragment duoc tao lai (xoay man hinh).
     */
    public void setContent(@Nullable String newContent) {

        if (newContent != null && newContent.equals(content)) {
            return;
        }

        content = newContent;

        if (newContent == null || newContent.trim().isEmpty()) {
            setImageDrawable(null);
            return;
        }

        setImageBitmap(encode(newContent, DEFAULT_SIZE_PX));
    }

    @Nullable
    public String getContent() {
        return content;
    }

    /**
     * Encode {@code text} thanh bitmap vuong {@code sizePx}.
     *
     * <p>Dung muc sua loi {@code M}: du de quet bang camera thuong trong khi
     * khong lam ma day dac kho doc tren man hinh nho.
     *
     * @return null khi ZXing tu choi (chuoi qua dai voi muc sua loi nay)
     */
    @Nullable
    private static Bitmap encode(@NonNull String text, int sizePx) {

        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, MARGIN_MODULES);

        try {
            BitMatrix matrix = new QRCodeWriter().encode(
                    text, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);

            int width = matrix.getWidth();
            int height = matrix.getHeight();

            int[] pixels = new int[width * height];

            for (int y = 0; y < height; y++) {
                int offset = y * width;
                for (int x = 0; x < width; x++) {
                    pixels[offset + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
                }
            }

            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height);
            return bitmap;

        } catch (WriterException | IllegalArgumentException e) {
            return null;
        }
    }
}