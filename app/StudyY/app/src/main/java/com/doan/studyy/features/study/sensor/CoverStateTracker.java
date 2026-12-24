package com.doan.studyy.features.study.sensor;

import androidx.annotation.NonNull;

/**
 * Quyết định khi nào báo server "bị che" / "không bị che".
 *
 * <h3>Vì sao tách thành lớp riêng</h3>
 * <p>Đây là phần dễ sai nhất của tính năng, và sai ở đây không bao giờ hiện ra
 * thành lỗi: nó chỉ làm số giờ học sai. Tách khỏi {@link FaceDownDetector}
 * (có {@code SensorManager} + {@code Handler}, không chạy được trên JVM) để
 * khóa lại bằng test thường.
 *
 * <h3>Bất biến quan trọng nhất</h3>
 * <p>Mỗi lần báo {@code face-down} **phải** có đúng một lần {@code pick-up}
 * tương ứng. Nếu bỏ qua {@code pick-up} (ví dụ lọc "đoạn quá ngắn"), phiên
 * kẹt ở trạng thái {@code STUDYING} vĩnh viễn: đồng hồ chạy mãi dù người dùng
 * đã nhấc máy lên, và tổng giờ học phồng lên không giới hạn.
 *
 * <p>Ngược lại, báo lặp {@code face-down} hai lần liên tiếp chỉ tốn một vòng
 * mạng (server idempotent), nên ở đây chống lặp để giảm nhiễu.
 */
public final class CoverStateTracker {

    /** Nơi nhận lệnh; test tiêm bản giả để đếm số lần gọi. */
    public interface Sink {

        /** Bắt đầu/tiếp tục tính giờ. */
        void faceDown();

        /** Tạm dừng và cộng dồn thời gian. */
        void pickUp();
    }

    /** Trạng thái đã báo gần nhất: {@code true} = đang báo "bị che". */
    private boolean covered;

    /**
     * Nạp trạng thái mới từ cảm biến.
     *
     * @param coveredNow cảm biến có đang bị che hay không
     * @param sink       nơi nhận lệnh; chỉ bị gọi khi trạng thái **thật sự đổi**
     * @return {@code true} khi có lệnh được gửi đi
     */
    public boolean update(boolean coveredNow, @NonNull Sink sink) {

        if (coveredNow == covered) {
            return false;
        }

        covered = coveredNow;

        if (coveredNow) {
            sink.faceDown();
        } else {
            sink.pickUp();
        }

        return true;
    }

    /** Đang ở trạng thái "đã báo bị che" hay không. */
    public boolean isCovered() {
        return covered;
    }

    /**
     * Quên trạng thái cũ khi dừng theo dõi.
     *
     * <p>Lần {@code start} sau phải báo lại sự kiện đầu tiên, dù nó giống lần
     * trước: người dùng có thể đã nhấc máy lên trong lúc service không chạy.
     */
    public void reset() {
        covered = false;
    }
}
