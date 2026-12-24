package com.doan.studyy.features.study.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudySession;

/**
 * Bọc các endpoint {@code /study-sessions/**}.
 *
 * <p>Tất cả đi qua auth service (proxy), dùng chung access token với phần auth.
 * Study service thật vẫn chỉ nghe {@code 127.0.0.1:8082}.
 *
 * <p>Không có {@code sessionId} được lưu ở đây: phiên hiện tại luôn do server
 * quyết định ({@link #active()}), nên app mở lại sau khi bị kill vẫn tìm lại
 * được phiên đang học.
 */
public class StudyRepository extends BaseRepository {

    public StudyRepository() {
        super();
    }

    /**
     * Bắt đầu phiên. Idempotent: đã có phiên đang hoạt động thì server trả lại
     * chính phiên đó, không tạo phiên mới.
     */
    @NonNull
    public ApiCall<StudySession> start(@NonNull StudyActivityType type) {
        return ApiClient.get().api().startStudySession(type);
    }

    /** Kết thúc phiên và chốt số giây. Idempotent. */
    @NonNull
    public ApiCall<StudySession> end(long sessionId) {
        return ApiClient.get().api().endStudySession(sessionId);
    }

    /** Báo server "tôi vẫn đang học" — gọi mỗi 45 giây khi app còn mở. */
    @NonNull
    public ApiCall<StudySession> heartbeat(long sessionId) {
        return ApiClient.get().api().heartbeat(sessionId);
    }

    /** Heartbeat khi không nhớ id; {@code null} nếu không có phiên. */
    @NonNull
    public ApiCall<StudySession> heartbeatActive() {
        return ApiClient.get().api().heartbeatActive();
    }

    /** Phiên đang hoạt động; {@code null} nếu không có. */
    @NonNull
    public ApiCall<StudySession> active() {
        return ApiClient.get().api().activeStudySession();
    }

    /** Úp điện thoại xuống: bắt đầu (hoặc tiếp tục) tính giờ. */
    @NonNull
    public ApiCall<StudySession> faceDown(long sessionId) {
        return ApiClient.get().api().faceDown(sessionId);
    }

    /** Nhấc điện thoại lên: tạm dừng và cộng dồn thời gian. */
    @NonNull
    public ApiCall<StudySession> pickUp(long sessionId) {
        return ApiClient.get().api().pickUp(sessionId);
    }

    /** Phiên {@code OUTSIDE_STUDY} đang hoạt động; {@code null} nếu không có. */
    @NonNull
    public ApiCall<StudySession> activeOutsideStudy() {
        return ApiClient.get().api().activeOutsideStudy();
    }
}
