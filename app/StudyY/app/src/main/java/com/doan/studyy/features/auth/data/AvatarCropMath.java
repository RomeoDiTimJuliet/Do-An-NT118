package com.doan.studyy.features.auth.data;

/**
 * Toán của màn cắt ảnh đại diện (thuần Java để kiểm thử trên JVM).
 *
 * <p>Ảnh được vẽ tại góc trái-trên ({@code left}, {@code top}) với hệ số {@code scale} (px màn hình
 * trên 1 px ảnh). Vòng tròn cắt có tâm ({@code cx}, {@code cy}) và đường kính {@code circle}.
 * Người dùng kéo/phóng ảnh dưới vòng tròn đứng yên; kết quả là hình vuông ngoại tiếp vòng tròn.
 */
public final class AvatarCropMath {

    /** Phóng tối đa gấp bấy nhiêu lần so với mức vừa phủ kín vòng tròn. */
    public static final float MAX_ZOOM = 4f;

    private AvatarCropMath() {
    }

    /** Hệ số nhỏ nhất để cạnh ngắn của ảnh vừa phủ kín vòng tròn (không để hở). */
    public static float minScale(int imageW, int imageH, float circle) {
        return circle / Math.min(imageW, imageH);
    }

    public static float clampScale(float scale, int imageW, int imageH, float circle) {
        float min = minScale(imageW, imageH, circle);
        return Math.max(min, Math.min(min * MAX_ZOOM, scale));
    }

    /** Vị trí góc trái-trên để tâm ảnh trùng tâm vòng tròn. */
    public static float[] centeredOffset(float scale, int imageW, int imageH, float cx, float cy) {
        return new float[]{cx - imageW * scale / 2f, cy - imageH * scale / 2f};
    }

    /** Ép vị trí để vòng tròn luôn nằm trọn trong ảnh. */
    public static float[] clampOffset(float left, float top, float scale, int imageW, int imageH,
                                      float cx, float cy, float circle) {
        float half = circle / 2f;
        float w = imageW * scale;
        float h = imageH * scale;
        // Mép trái của ảnh không được qua mép trái hộp; mép phải không được lọt vào trong hộp.
        float minLeft = cx + half - w;
        float maxLeft = cx - half;
        float minTop = cy + half - h;
        float maxTop = cy - half;
        return new float[]{
                Math.max(minLeft, Math.min(maxLeft, left)),
                Math.max(minTop, Math.min(maxTop, top)),
        };
    }

    /** Vị trí mới khi đổi hệ số, giữ nguyên điểm ảnh đang nằm dưới ngón tay ({@code fx}, {@code fy}). */
    public static float[] zoomAround(float left, float top, float oldScale, float newScale,
                                     float fx, float fy) {
        float ratio = newScale / oldScale;
        return new float[]{fx - (fx - left) * ratio, fy - (fy - top) * ratio};
    }

    /**
     * Hình vuông trong ảnh gốc dưới vòng tròn: {x, y, cạnh}. Luôn nằm trọn trong ảnh dù làm tròn.
     */
    public static int[] cropRect(float left, float top, float scale, float cx, float cy, float circle,
                                 int imageW, int imageH) {
        float half = circle / 2f;
        int x = Math.round((cx - half - left) / scale);
        int y = Math.round((cy - half - top) / scale);
        int side = Math.round(circle / scale);

        side = Math.max(1, Math.min(side, Math.min(imageW, imageH)));
        x = Math.max(0, Math.min(x, imageW - side));
        y = Math.max(0, Math.min(y, imageH - side));
        return new int[]{x, y, side};
    }
}
