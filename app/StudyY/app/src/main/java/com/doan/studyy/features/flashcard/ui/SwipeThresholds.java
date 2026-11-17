package com.doan.studyy.features.flashcard.ui;

/** Nguong vuot cua man Flashcard, tach rieng de test duoc ma khong can View. */
final class SwipeThresholds {

    /** Keo hang bo the qua ty le nay chieu rong thi hoi xoa. */
    static final float DELETE_FRACTION = 0.35f;

    /** Keo the hoc qua ty le nay chieu rong thi tinh la da thuoc / chua thuoc. */
    static final float RATE_FRACTION = 0.3f;

    private SwipeThresholds() {
    }

    /** {@code translationX} am la dang vuot sang trai. */
    static boolean shouldDelete(float translationX, float width) {
        return width > 0f && translationX <= -width * DELETE_FRACTION;
    }

    /** {@code translationX} duong la dang vuot sang phai (mo man sua). */
    static boolean shouldEdit(float translationX, float width) {
        return width > 0f && translationX >= width * DELETE_FRACTION;
    }

    /** Tien do keo the tu -1 (het nguong trai) den 1 (het nguong phai), de hien dan icon. */
    static float rateProgress(float dx, float width) {
        if (width <= 0f) {
            return 0f;
        }
        return Math.max(-1f, Math.min(1f, dx / (width * RATE_FRACTION)));
    }

    /** 1 = vuot phai (da thuoc), -1 = vuot trai (chua thuoc), 0 = chua du de tinh. */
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
