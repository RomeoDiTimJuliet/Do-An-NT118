package com.doan.studyy.features.calendar.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;

/**
 * Truy vấn {@link SavedStateHandle} của một màn hình cụ thể trong module 6.
 *
 * <p>Lý do không dùng {@code getCurrentBackStackEntry()}: khi Back (pop back
 * stack), FragmentManager tạo lại view của fragment bị lộ ra TRƯỚC khi
 * NavController cập nhật destination hiện tại, nên hàm đó vẫn trả về màn hình
 * vừa rồi. Đọc nhầm entry sẽ lấy sai handle — mất dữ liệu nhập và mất kết quả
 * trả về từ màn chọn giờ.
 *
 * <p>Tìm theo id destination là thông tin bất biến.
 */
final class CalendarHandles {

    private CalendarHandles() {
        throw new AssertionError("Khong tao instance cho CalendarHandles");
    }

    /**
     * Handle của màn hình {@code destinationId}, hoặc {@code null} nếu màn hình
     * không còn trong back stack.
     */
    @Nullable
    static SavedStateHandle find(@NonNull NavController controller, int destinationId) {
        try {
            NavBackStackEntry entry = controller.getBackStackEntry(destinationId);
            return entry.getSavedStateHandle();
        } catch (IllegalArgumentException e) {
            // Màn hình không nằm trong back stack (ví dụ mở bằng deep link rồi
            // bị pop): người gọi tự quyết định dùng handle tạm.
            return null;
        }
    }

    /**
     * Như {@link #find} nhưng luôn trả về một handle dùng được.
     *
     * @param fallback handle tạm dùng khi màn hình không còn trong back stack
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