package com.doan.studyy.features.auth.data;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Toán của màn cắt ảnh đại diện. Tham số {@code circle} là ĐƯỜNG KÍNH vòng tròn (px màn hình),
 * tâm vòng tròn ở ({@code cx}, {@code cy}); ảnh vẽ tại góc trái-trên ({@code left}, {@code top})
 * với hệ số {@code scale}.
 */
public class AvatarCropMathTest {

    private static final float EPS = 0.001f;

    @Test
    public void minScaleMakesTheShortSideCoverTheCircle() {
        // Ảnh ngang 400x200, vòng tròn 100: cạnh ngắn (200) phải phủ kín 100 => 0.5.
        assertEquals(0.5f, AvatarCropMath.minScale(400, 200, 100f), EPS);
        // Ảnh dọc 200x400 cũng vậy.
        assertEquals(0.5f, AvatarCropMath.minScale(200, 400, 100f), EPS);
        // Ảnh nhỏ hơn vòng tròn thì phải phóng to.
        assertEquals(2f, AvatarCropMath.minScale(50, 80, 100f), EPS);
    }

    @Test
    public void clampScaleStaysBetweenMinAndMaxZoom() {
        float min = AvatarCropMath.minScale(400, 200, 100f); // 0.5
        assertEquals(min, AvatarCropMath.clampScale(0.1f, 400, 200, 100f), EPS);
        assertEquals(min * AvatarCropMath.MAX_ZOOM, AvatarCropMath.clampScale(99f, 400, 200, 100f), EPS);
        assertEquals(1f, AvatarCropMath.clampScale(1f, 400, 200, 100f), EPS);
    }

    @Test
    public void clampOffsetKeepsTheCircleInsideTheImage() {
        // Ảnh 400x200 ở scale 0.5 => 200x100 trên màn hình. Vòng tròn tâm (100,100) đường kính 100
        // => hộp [50,150]x[50,150]. Ảnh chỉ được kéo sao cho vẫn phủ kín hộp này.
        float[] centered = AvatarCropMath.clampOffset(0f, 0f, 0.5f, 400, 200, 100f, 100f, 100f);
        // left trong [150-200, 50] = [-50, 50] nên 0 giữ nguyên; top chỉ có 50 (vừa khít chiều cao).
        assertEquals(0f, centered[0], EPS);
        assertEquals(50f, centered[1], EPS);

        float[] tooFarRight = AvatarCropMath.clampOffset(500f, 50f, 0.5f, 400, 200, 100f, 100f, 100f);
        assertEquals(50f, tooFarRight[0], EPS);

        float[] tooFarLeft = AvatarCropMath.clampOffset(-500f, 50f, 0.5f, 400, 200, 100f, 100f, 100f);
        assertEquals(-50f, tooFarLeft[0], EPS);
    }

    @Test
    public void centeredOffsetPutsTheImageCenterUnderTheCircleCenter() {
        float scale = AvatarCropMath.minScale(400, 200, 100f);
        float[] offset = AvatarCropMath.centeredOffset(scale, 400, 200, 100f, 100f);
        // Ảnh 200x100 đặt giữa tâm (100,100): left = 100 - 100 = 0, top = 100 - 50 = 50.
        assertArrayEquals(new float[]{0f, 50f}, offset, EPS);
    }

    @Test
    public void cropRectIsTheSquareUnderTheCircleInImagePixels() {
        float scale = 0.5f;
        float[] offset = AvatarCropMath.centeredOffset(scale, 400, 200, 100f, 100f);
        int[] rect = AvatarCropMath.cropRect(offset[0], offset[1], scale, 100f, 100f, 100f, 400, 200);
        // Hộp vòng tròn [50,150] -> ảnh gốc: (50 - 0) / 0.5 = 100, cạnh 100 / 0.5 = 200.
        assertArrayEquals(new int[]{100, 0, 200}, rect);
    }

    @Test
    public void cropRectNeverLeavesTheImage() {
        // Làm tròn có thể đẩy hình vuông lệch 1px ra ngoài; kết quả phải luôn nằm trong ảnh.
        int w = 333;
        int h = 217;
        float circle = 91f;
        float scale = AvatarCropMath.minScale(w, h, circle) * 1.37f;
        float[] offset = AvatarCropMath.clampOffset(-1000f, -1000f, scale, w, h, 150f, 150f, circle);
        int[] rect = AvatarCropMath.cropRect(offset[0], offset[1], scale, 150f, 150f, circle, w, h);
        assertTrue(rect[0] >= 0 && rect[1] >= 0);
        assertTrue(rect[2] > 0);
        assertTrue(rect[0] + rect[2] <= w);
        assertTrue(rect[1] + rect[2] <= h);
    }

    @Test
    public void zoomingKeepsThePointUnderTheFingerFixed() {
        float scale = 0.5f;
        float[] offset = AvatarCropMath.centeredOffset(scale, 400, 200, 100f, 100f);
        float focusX = 80f;
        float focusY = 90f;
        float imgXBefore = (focusX - offset[0]) / scale;
        float imgYBefore = (focusY - offset[1]) / scale;

        float newScale = 1.0f;
        float[] zoomed = AvatarCropMath.zoomAround(offset[0], offset[1], scale, newScale, focusX, focusY);

        assertEquals(imgXBefore, (focusX - zoomed[0]) / newScale, EPS);
        assertEquals(imgYBefore, (focusY - zoomed[1]) / newScale, EPS);
    }
}
