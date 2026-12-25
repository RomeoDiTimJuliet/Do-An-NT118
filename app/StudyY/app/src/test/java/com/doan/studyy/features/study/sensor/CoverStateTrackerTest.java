package com.doan.studyy.features.study.sensor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Bất biến của việc báo server khi cảm biến bị che / không bị che.
 *
 * <h3>Lỗi thật đã xảy ra</h3>
 * <p>Ban đầu {@code StudySensorCoordinator} có ý định "lọc đoạn ngắn hơn 1
 * giây" để segment không bị cắt vụn. Nhưng nó gửi {@code face-down} ngay rồi
 * mới lọc lúc nhấc lên: đoạn 500ms -> gửi face-down, bỏ qua pick-up. Phiên
 * kẹt ở {@code STUDYING} vĩnh viễn, đồng hồ chạy mãi, tổng giờ học phồng lên.
 *
 * <p>Test ở đây khóa lại: **mỗi face-down phải có đúng một pick-up**, và không
 * có lệnh nào được gửi khi trạng thái không đổi.
 */
public class CoverStateTrackerTest {

    /** Ghi lại thứ tự lệnh để kiểm tra cặp face-down/pick-up. */
    private static final class RecordingSink implements CoverStateTracker.Sink {

        final List<String> calls = new ArrayList<>();

        @Override
        public void faceDown() {
            calls.add("down");
        }

        @Override
        public void pickUp() {
            calls.add("up");
        }
    }

    @Test
    public void cheLanDau_gui_faceDown_dung_mot_lan() {
        CoverStateTracker tracker = new CoverStateTracker();
        RecordingSink sink = new RecordingSink();

        assertTrue(tracker.update(true, sink));

        assertEquals(1, sink.calls.size());
        assertEquals("down", sink.calls.get(0));
    }

    @Test
    public void camBienBaoLaiBiChe_khongGuiLap() {
        CoverStateTracker tracker = new CoverStateTracker();
        RecordingSink sink = new RecordingSink();

        tracker.update(true, sink);
        // Cảm biến on-change có thể bắn lại cùng giá trị khi rời màn hình.
        for (int i = 0; i < 5; i++) {
            assertFalse(tracker.update(true, sink));
        }

        assertEquals(1, sink.calls.size());
    }

    @Test
    public void nhacLen_gui_pickUp() {
        CoverStateTracker tracker = new CoverStateTracker();
        RecordingSink sink = new RecordingSink();

        tracker.update(true, sink);
        assertTrue(tracker.update(false, sink));

        assertEquals(2, sink.calls.size());
        assertEquals("up", sink.calls.get(1));
    }

    @Test
    public void camBienBaoLaiKhongBiChe_khongGuiLap() {
        CoverStateTracker tracker = new CoverStateTracker();
        RecordingSink sink = new RecordingSink();

        tracker.update(true, sink);
        tracker.update(false, sink);

        for (int i = 0; i < 3; i++) {
            assertFalse(tracker.update(false, sink));
        }

        assertEquals(2, sink.calls.size());
    }

    @Test
    public void moiFaceDown_deu_co_dung_mot_pickUp() {
        CoverStateTracker tracker = new CoverStateTracker();
        RecordingSink sink = new RecordingSink();

        // Chuỗi thao tác thật: đặt xuống, nhấc lên, đặt xuống, nhấc lên.
        boolean[] readings = {
                true, true, false, false, true, false, false, true, true, false
        };

        for (boolean reading : readings) {
            tracker.update(reading, sink);
        }

        assertEquals("down", sink.calls.get(0));
        assertEquals("up", sink.calls.get(1));
        assertEquals("down", sink.calls.get(2));
        assertEquals("up", sink.calls.get(3));
        assertEquals("down", sink.calls.get(4));
        assertEquals("up", sink.calls.get(5));
        assertEquals(6, sink.calls.size());

        // Cân bằng: không có face-down nào bị bỏ lại không đóng.
        assertEquals(count(sink.calls, "down"), count(sink.calls, "up"));
    }

    @Test
    public void reset_deLanSauBaoLaiSuKienDauTien() {
        CoverStateTracker tracker = new CoverStateTracker();
        RecordingSink sink = new RecordingSink();

        tracker.update(true, sink);
        tracker.reset();

        // Sau reset, báo "bị che" lại phải gửi lệnh: người dùng có thể đã nhấc
        // máy lên trong lúc service không chạy.
        assertTrue(tracker.update(true, sink));
        assertEquals(2, sink.calls.size());
    }

    @Test
    public void isCovered_phanAnhTrangThaiDaBao() {
        CoverStateTracker tracker = new CoverStateTracker();
        RecordingSink sink = new RecordingSink();

        assertFalse(tracker.isCovered());

        tracker.update(true, sink);
        assertTrue(tracker.isCovered());

        tracker.update(false, sink);
        assertFalse(tracker.isCovered());
    }

    private static long count(List<String> values, String target) {
        return values.stream().filter(target::equals).count();
    }
}
