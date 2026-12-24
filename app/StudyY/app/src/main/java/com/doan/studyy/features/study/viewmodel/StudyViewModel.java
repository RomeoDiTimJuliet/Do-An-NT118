package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.doan.studyy.core.base.BaseViewModel;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Lớp cha của ViewModel cho 5 màn hình học ngoài app.
 *
 * <p>Không tự giữ phiên học: mọi thứ đều ủy thác cho
 * {@link StudySessionController} (singleton). Lý do: 5 màn hình là 5
 * {@code ViewModel} khác nhau, nếu mỗi cái giữ trạng thái riêng thì id phiên và
 * đồng hồ đếm sẽ mất khi chuyển màn hình.
 *
 * <p>Giữ {@code ViewModel} ở đây chỉ để Fragment có điểm observe theo
 * lifecycle và để sau này có thể thêm hành vi riêng cho từng màn hình.
 */
public abstract class StudyViewModel extends BaseViewModel {

    protected final StudySessionController controller;

    protected StudyViewModel() {
        this(StudySessionController.get());
    }

    protected StudyViewModel(@NonNull StudySessionController controller) {
        this.controller = controller;
    }

    // --------------------------------------------------------------- dữ liệu

    /** Phiên hiện tại; null khi không có. */
    @NonNull
    public LiveData<StudySession> getSession() {
        return controller.getSession();
    }

    /** Số giây học để hiển thị, cập nhật mỗi giây khi đang STUDYING. */
    @NonNull
    public LiveData<Long> getDisplaySeconds() {
        return controller.getDisplaySeconds();
    }

    /** Lỗi gần nhất từ server. */
    @NonNull
    public LiveData<ApiException> getError() {
        return controller.getError();
    }

    /**
     * Phiên hiện tại (đọc đồng bộ, không qua LiveData).
     *
     * <p>Dùng trong callback cảm biến: cần biết ngay có phiên hay chưa để
     * quyết định gọi {@code face-down} hay chờ response {@code start}.
     */
    @Nullable
    public StudySession currentSession() {
        return controller.currentSession();
    }

    public void clearError() {
        controller.clearError();
    }

    // --------------------------------------------------------------- hành động

    /** Bắt đầu phiên {@code OUTSIDE_STUDY} (WAITING, chưa tính giờ). */
    public void startOutsideStudy() {
        controller.startOutsideStudy();
    }

    /** Lấy lại phiên đang hoạt động (mở lại app sau khi bị kill). */
    public void refreshActive() {
        controller.refreshActive();
    }

    /** Lấy lại phiên chỉ khi đang không đếm giờ và không tạo phiên. */
    public void refreshActiveIfIdle() {
        controller.refreshActiveIfIdle();
    }

    /** Úp máy xuống: bắt đầu/tiếp tục tính giờ. */
    public void faceDown() {
        controller.faceDown();
    }

    /** Nhấc máy lên: tạm dừng và cộng dồn thời gian. */
    public void pickUp() {
        controller.pickUp();
    }

    /** Kết thúc phiên. */
    public void finish() {
        controller.finish();
    }

    /** Ngừng đồng hồ + heartbeat khi rời hẳn luồng màn hình. */
    public void stopTimers() {
        controller.stopTimers();
    }
}
