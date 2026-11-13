package com.doan.studyy.features.calendar.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;

/**
 * Truy van {@link SavedStateHandle} cua mot man hinh cu the trong module 6.
 *
 * <p>Ly do khong dung {@code getCurrentBackStackEntry()}: khi Back (pop back
 * stack), FragmentManager tao lai view cua fragment bi lo ra TRUOC khi
 * NavController cap nhat destination hien tai, nen ham do van tra ve man hinh
 * vua roi. Doc nham entry se lay sai handle — mat du lieu nhap va mat ket qua
 * tra ve tu man chon gio.
 *
 * <p>Tim theo id destination la thong tin bat bien.
 */
final class CalendarHandles {

    private CalendarHandles() {
        throw new AssertionError("Khong tao instance cho CalendarHandles");
    }

    /**
     * Handle cua man hinh {@code destinationId}, hoac {@code null} neu man hinh
     * khong con trong back stack.
     */
    @Nullable
    static SavedStateHandle find(@NonNull NavController controller, int destinationId) {
        try {
            NavBackStackEntry entry = controller.getBackStackEntry(destinationId);
            return entry.getSavedStateHandle();
        } catch (IllegalArgumentException e) {
            // Man hinh khong nam trong back stack (vi du mo bang deep link roi
            // bi pop): nguoi goi tu quyet dinh dung handle tam.
            return null;
        }
    }

    /**
     * Nhu {@link #find} nhung luon tra ve mot handle dung duoc.
     *
     * @param fallback handle tam dung khi man hinh khong con trong back stack
     */
    @NonNull
    static SavedStateHandle findOr(
            @NonNull NavController controller,
            int destinationId,
            @NonNull SavedStateHandle fallback
    ) {
        SavedStateHandle found = find(controller, destinationId);
        return found == null ? fallback : found;
    }
}