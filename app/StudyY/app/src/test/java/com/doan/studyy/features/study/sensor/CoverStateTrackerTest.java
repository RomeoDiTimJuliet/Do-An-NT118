package com.doan.studyy.features.study.sensor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Bat bien cua viec bao server khi cam bien bi che / khong bi che.
 *
 * <h3>Loi that da xay ra</h3>
 * <p>Ban dau {@code StudySensorCoordinator} co y dinh "loc doan ngan hon 1
 * giay" de segment khong bi cat vun. Nhung no gui {@code face-down} ngay roi
 * moi loc luc nhac len: doan 500ms -> gui face-down, bo qua pick-up. Phien
 * ket o {@code STUDYING} vinh vien, dong ho chay mai, tong gio hoc phong len.
 *
 * <p>Test o day khoa lai: **moi face-down phai co dung mot pick-up**, va khong
 * co lenh nao duoc gui khi trang thai khong doi.
 */
public class CoverStateTrackerTest {

    /** Ghi lai thu tu lenh de kiem tra cap face-down/pick-up. */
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
        // Cam bien on-change co the ban lai cung gia tri khi roi man hinh.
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

        // Chuoi thao tac that: dat xuong, nhac len, dat xuong, nhac len.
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

        // Cân bằng: khong co face-down nao bi bo lai khong dong.
        assertEquals(count(sink.calls, "down"), count(sink.calls, "up"));
    }

    @Test
    public void reset_deLanSauBaoLaiSuKienDauTien() {
        CoverStateTracker tracker = new CoverStateTracker();
        RecordingSink sink = new RecordingSink();

        tracker.update(true, sink);
        tracker.reset();

        // Sau reset, bao "bi che" lai phai gui lenh: nguoi dung co the da nhac
        // may len trong luc service khong chay.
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
