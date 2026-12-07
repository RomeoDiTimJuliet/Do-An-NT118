package com.example.demo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.InetAddress;
import java.util.Base64;

import javax.imageio.ImageIO;

class AdminImageProcessorTest {

    /** WebP lossless 60x30: nua trai do, nua phai xanh duong. */
    private static final String WEBP = "UklGRioAAABXRUJQVlA4TB0AAAAvO0AHAA8Q87//8x8OCLONanb+VEO4b0T/oxr8BAA=";
    /** JPEG he mau CMYK 60x30 cung bo cuc. */
    private static final String JPEG_CMYK = "/9j/7gAOQWRvYmUAZAAAAAAA/9sAQwAIBgYHBgUIBwcHCQkICgwUDQwLCwwZEhMPFB0aHx4dGhwcICQuJyAiLCMcHCg3KSwwMTQ0NB8nOT04MjwuMzQy/8AAFAgAHgA8BEMRAE0RAFkRAEsRAP/EAB8AAAEFAQEBAQEBAAAAAAAAAAABAgMEBQYHCAkKC//EALUQAAIBAwMCBAMFBQQEAAABfQECAwAEEQUSITFBBhNRYQcicRQygZGhCCNCscEVUtHwJDNicoIJChYXGBkaJSYnKCkqNDU2Nzg5OkNERUZHSElKU1RVVldYWVpjZGVmZ2hpanN0dXZ3eHl6g4SFhoeIiYqSk5SVlpeYmZqio6Slpqeoqaqys7S1tre4ubrCw8TFxsfIycrS09TV1tfY2drh4uPk5ebn6Onq8fLz9PX29/j5+v/aAA4EQwBNAFkASwAAPwD3+vn+vn+vf6KKKKKKKK8/+Nv/ACSHXf8At3/9KI6K9A+CX/JXtC/7eP8A0nkor5Aor6/ooooooooooooor7/or4Aooooooooorz/42/8AJIdd/wC3f/0ojor0D4Jf8le0L/t4/wDSeSivkCivr+iiiiiiiiiiiiivv+ivgCiiiiiiiiivP/jb/wAkh13/ALd//SiOivQPgl/yV7Qv+3j/ANJ5KK+QKK+v6KKKKKKKKKKKKK+/6K+AKKKKKKKKKK8/+Nv/ACSHXf8At3/9KI6K9A+CX/JXtC/7eP8A0nkor5Aor6/ooooooooooooor//Z";

    private static BufferedImage wide(int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                image.setRGB(x, y, x < w / 2 ? Color.RED.getRGB() : Color.BLUE.getRGB());
            }
        }
        return image;
    }

    private static byte[] encode(BufferedImage image, String format) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, format, out), "khong ghi duoc " + format);
        return out.toByteArray();
    }

    private static BufferedImage decode(byte[] jpeg) throws Exception {
        return ImageIO.read(new ByteArrayInputStream(jpeg));
    }

    private static void assertCenteredSquare(byte[] out, int expectedSide) throws Exception {
        BufferedImage result = decode(out);
        assertEquals(expectedSide, result.getWidth());
        assertEquals(expectedSide, result.getHeight());
        // Anh goc ngang 2:1 chia doi do|xanh. Cat vuong chinh giua phai con ca hai nua.
        Color left = new Color(result.getRGB(result.getWidth() / 8, result.getHeight() / 2));
        Color right = new Color(result.getRGB(result.getWidth() * 7 / 8, result.getHeight() / 2));
        assertTrue(left.getRed() > 150 && left.getBlue() < 100, "trai phai do: " + left);
        assertTrue(right.getBlue() > 150 && right.getRed() < 100, "phai phai xanh: " + right);
    }

    @Test
    void cropsLandscapePngToCenteredSquare() throws Exception {
        assertCenteredSquare(AdminImageProcessor.squareJpeg(encode(wide(400, 200), "png")), 200);
    }

    @Test
    void cropsPortraitToCenteredSquare() throws Exception {
        BufferedImage tall = new BufferedImage(100, 300, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 300; y++) {
            for (int x = 0; x < 100; x++) {
                tall.setRGB(x, y, y < 100 ? Color.RED.getRGB() : y < 200 ? Color.GREEN.getRGB() : Color.BLUE.getRGB());
            }
        }
        BufferedImage result = decode(AdminImageProcessor.squareJpeg(encode(tall, "png")));
        assertEquals(100, result.getWidth());
        assertEquals(100, result.getHeight());
        Color middle = new Color(result.getRGB(50, 50));
        assertTrue(middle.getGreen() > 150 && middle.getRed() < 100, "giua phai la xanh la: " + middle);
    }

    @Test
    void readsEveryCommonFormat() throws Exception {
        for (String format : new String[]{"png", "gif", "bmp", "jpeg", "tiff"}) {
            BufferedImage source = wide(120, 60);
            byte[] raw = encode(source, format);
            byte[] out = AdminImageProcessor.squareJpeg(raw);
            BufferedImage result = decode(out);
            assertEquals(60, result.getWidth(), format);
            assertEquals(60, result.getHeight(), format);
        }
    }

    @Test
    void readsWebp() throws Exception {
        assertCenteredSquare(AdminImageProcessor.squareJpeg(Base64.getDecoder().decode(WEBP)), 30);
    }

    @Test
    void readsCmykJpegWhichPlainImageIoRejects() throws Exception {
        byte[] out = AdminImageProcessor.squareJpeg(Base64.getDecoder().decode(JPEG_CMYK));
        BufferedImage result = decode(out);
        assertEquals(30, result.getWidth());
        // CMYK phai ra mau hop ly (khong den/xam nhu khi doc sai he mau)
        Color left = new Color(result.getRGB(4, 15));
        assertTrue(left.getRed() > left.getBlue() + 80, "nua trai phai do hon xanh: " + left);
    }

    @Test
    void transparentImageGetsWhiteBackground() throws Exception {
        BufferedImage clear = new BufferedImage(20, 40, BufferedImage.TYPE_INT_ARGB);
        BufferedImage result = decode(AdminImageProcessor.squareJpeg(encode(clear, "png")));
        Color pixel = new Color(result.getRGB(5, 5));
        assertTrue(pixel.getRed() > 240 && pixel.getGreen() > 240 && pixel.getBlue() > 240, "nen trang: " + pixel);
    }

    @Test
    void largeImageIsScaledDownAndStaysUnderTheServiceLimit() throws Exception {
        BufferedImage noisy = new BufferedImage(3000, 2000, BufferedImage.TYPE_INT_RGB);
        java.util.Random random = new java.util.Random(7);
        for (int x = 0; x < 3000; x += 1) {
            for (int y = 0; y < 2000; y += 1) {
                noisy.setRGB(x, y, random.nextInt(0xFFFFFF));
            }
        }
        byte[] out = AdminImageProcessor.squareJpeg(encode(noisy, "png"));
        assertTrue(out.length <= AdminImageProcessor.MAX_OUTPUT_BYTES, "kich thuoc " + out.length);
        BufferedImage result = decode(out);
        assertEquals(AdminImageProcessor.MAX_SIDE, result.getWidth());
        assertEquals(AdminImageProcessor.MAX_SIDE, result.getHeight());
    }

    @Test
    void rejectsGarbageAndEmpty() {
        assertThrows(IllegalArgumentException.class, () -> AdminImageProcessor.squareJpeg(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> AdminImageProcessor.squareJpeg(null));
        assertThrows(IllegalArgumentException.class,
                () -> AdminImageProcessor.squareJpeg("khong phai anh".getBytes()));
        // Dau PNG nhung hong giua chung
        assertThrows(IllegalArgumentException.class, () -> AdminImageProcessor.squareJpeg(
                new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3}));
    }

    @Test
    void internalAddressesAreBlocked() throws Exception {
        for (String ip : new String[]{"127.0.0.1", "10.1.2.3", "172.16.0.5", "192.168.1.1", "169.254.169.254",
                "0.0.0.0", "100.64.0.1", "::1", "fd00::1", "fe80::1"}) {
            assertTrue(RemoteImageFetcher.isInternal(InetAddress.getByName(ip)), ip);
        }
        for (String ip : new String[]{"198.18.0.1", "240.0.0.1", "255.255.255.255", "192.0.0.8",
                "64:ff9b::7f00:1", "2002:7f00:1::1", "::127.0.0.1"}) {
            assertTrue(RemoteImageFetcher.isInternal(InetAddress.getByName(ip)), ip);
        }
        for (String ip : new String[]{"8.8.8.8", "1.1.1.1", "93.184.216.34", "2606:4700:4700::1111"}) {
            assertFalse(RemoteImageFetcher.isInternal(InetAddress.getByName(ip)), ip);
        }
    }

    @Test
    void fetcherRefusesPrivateHostsAndBadSchemes() {
        RemoteImageFetcher strict = new RemoteImageFetcher(false);
        for (String url : new String[]{"http://127.0.0.1:1/x.png", "http://localhost/x.png",
                "http://169.254.169.254/latest/meta-data", "http://[::1]/x.png", "http://10.0.0.1/x.png"}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> strict.fetch(url), url);
            assertTrue(e.getMessage().contains("Không tải được ảnh"), url + " -> " + e.getMessage());
        }
        for (String url : new String[]{"file:///etc/passwd", "ftp://example.com/a.png", "gopher://x/", "javascript:alert(1)",
                "http://user:pw@example.com/a.png", "not a url", ""}) {
            assertThrows(IllegalArgumentException.class, () -> strict.fetch(url), url);
        }
    }
}
