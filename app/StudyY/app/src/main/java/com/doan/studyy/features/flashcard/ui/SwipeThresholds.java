package com.doan.studyy.features.flashcard.ui;

/** Ngưỡng vuốt của màn Flashcard, tách riêng để test được mà không cần View. */
final class SwipeThresholds {

    /** Kéo hàng bộ thẻ qua tỷ lệ này chiều rộng thì hỏi xóa. */
    static final float DELETE_FRACTION = 0.35f;

    /** Kéo thẻ học qua tỷ lệ này chiều rộng thì tính là đã thuộc / chưa thuộc. */
    static final float RATE_FRACTION = 0.3f;

    private SwipeThresholds() {
    }

    /** {@code translationX} âm là đang vuốt sang trái. */
    static boolean shouldDelete(float translationX, float width) {
        return width > 0f && translationX <= -width * DELETE_FRACTION;
    }

    /** {@code translationX} dương là đang vuốt sang phải (mở màn sửa). */
    static boolean shouldEdit(float translationX, float width) {
        return width > 0f && translationX >= width * DELETE_FRACTION;
    }

    /** Tiến độ kéo thẻ từ -1 (hết ngưỡng trái) đến 1 (hết ngưỡng phải), để hiện dần icon. */
    static float rateProgress(float dx, float width) {
        if (width <= 0f) {
            return 0f;
        }
        return Math.max(-1f, Math.min(1f, dx / (width * RATE_FRACTION)));
    }

    /** 1 = vuốt phải (đã thuộc), -1 = vuốt trái (chưa thuộc), 0 = chưa đủ để tính. */
    static int rateDirection(float dx, float width) {
        if (width <= 0f) {
            return 0;
        }
        if (dx >= width * RATE_FRACTION) {
            return 1;
        }
        if (dx <= -width * RATE_FRACTION) {
            return -1;
        }
        return 0;
    }
}
