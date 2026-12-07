package com.example.demo.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;

/**
 * Chuan hoa anh the flashcard: doc moi dinh dang ImageIO ho tro (JPEG ke ca CMYK, PNG, GIF, BMP,
 * WebP, TIFF), cat vuong chinh giua, thu nho toi da {@link #MAX_SIDE} px roi nen JPEG de luon nho hon
 * gioi han 1 MB cua service flashcard. Anh trong suot duoc ve len nen trang.
 */
final class AdminImageProcessor {

    /** Gioi han cua service flashcard la 1 MB; chua mot khoang an toan. */
    static final int MAX_OUTPUT_BYTES = 900 * 1024;
    static final int MAX_SIDE = 1024;
    /** Chong "bom giai nen": anh cang lon cang ton RAM luc doc. */
    static final long MAX_PIXELS = 24_000_000L;
    /** Toi da 2 anh duoc giai ma cung luc (moi anh lon co the ton ~100 MB heap). */
    private static final java.util.concurrent.Semaphore DECODE_SLOTS = new java.util.concurrent.Semaphore(2);

    private static final float[] QUALITIES = {0.88f, 0.8f, 0.7f, 0.6f, 0.5f, 0.4f, 0.3f};

    private AdminImageProcessor() {
    }

    /** JPEG vuong da nen. Nem {@link IllegalArgumentException} (thong diep tieng Viet) khi khong doc duoc. */
    static byte[] squareJpeg(byte[] raw) {
        if (raw == null || raw.length == 0) {
            throw new IllegalArgumentException("Ảnh trống");
        }
        BufferedImage source = decode(raw);
        int side = Math.min(source.getWidth(), source.getHeight());
        BufferedImage square = source.getSubimage(
                (source.getWidth() - side) / 2, (source.getHeight() - side) / 2, side, side);
        int target = Math.min(side, MAX_SIDE);

        BufferedImage canvas = new BufferedImage(target, target, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, target, target);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(square, 0, 0, target, target, null);
        } finally {
            g.dispose();
        }
        return encode(canvas);
    }

    private static BufferedImage decode(byte[] raw) {
        boolean acquired;
        try {
            acquired = DECODE_SLOTS.tryAcquire(30, java.util.concurrent.TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalArgumentException("Bị gián đoạn khi xử lý ảnh");
        }
        if (!acquired) {
            throw new IllegalArgumentException("Máy chủ đang bận xử lý ảnh, thử lại sau");
        }
        try {
            return decodeNow(raw);
        } finally {
            DECODE_SLOTS.release();
        }
    }

    private static BufferedImage decodeNow(byte[] raw) {
        ImageIO.setUseCache(false);
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(raw))) {
            Iterator<ImageReader> readers = in == null ? null : ImageIO.getImageReaders(in);
            if (readers == null || !readers.hasNext()) {
                throw new IllegalArgumentException(
                        "Không nhận ra định dạng ảnh (hỗ trợ JPEG, PNG, GIF, BMP, WebP, TIFF)");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels <= 0 || pixels > MAX_PIXELS) {
                    throw new IllegalArgumentException("Ảnh quá lớn (tối đa 24 triệu điểm ảnh)");
                }
                BufferedImage image = reader.read(0);
                if (image == null || image.getWidth() < 1 || image.getHeight() < 1) {
                    throw new IllegalArgumentException("Không đọc được ảnh");
                }
                return image;
            } finally {
                reader.dispose();
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException("Không đọc được ảnh (tệp hỏng hoặc không đúng định dạng)");
        }
    }

    private static byte[] encode(BufferedImage image) {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IllegalStateException("Máy chủ không có bộ mã hóa JPEG");
        }
        ImageWriter writer = writers.next();
        try {
            byte[] last = null;
            for (float quality : QUALITIES) {
                ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                try (MemoryCacheImageOutputStream stream = new MemoryCacheImageOutputStream(out)) {
                    writer.setOutput(stream);
                    writer.write(null, new IIOImage(image, null, null), param);
                }
                last = out.toByteArray();
                if (last.length <= MAX_OUTPUT_BYTES) {
                    return last;
                }
            }
            throw new IllegalArgumentException("Không nén được ảnh xuống dưới 900 KB");
        } catch (IOException e) {
            throw new IllegalArgumentException("Không nén được ảnh");
        } finally {
            writer.dispose();
        }
    }
}
