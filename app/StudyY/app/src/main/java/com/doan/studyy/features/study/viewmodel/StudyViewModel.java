package com.doan.studyy.features.study.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.doan.studyy.core.base.BaseViewModel;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.data.model.StudySession;
import com.doan.studyy.features.study.data.StudySessionController;

/**
 * Lop cha cua ViewModel cho 5 man hinh hoc ngoai app.
 *
 * <p>Khong tu giu phien hoc: moi thu deu uy thac cho
 * {@link StudySessionController} (singleton). Ly do: 5 man hinh la 5
 * {@code ViewModel} khac nhau, neu moi cai giu trang thai rieng thi id phien va
 * dong ho dem se mat khi chuyen man hinh.
 *
 * <p>Giữ {@code ViewModel} o day chi de Fragment co diem observe theo
 * lifecycle va de sau nay co the them hanh vi rieng cho tung man hinh.
 */
public abstract class StudyViewModel extends BaseViewModel {

    protected final StudySessionController controller;

    protected StudyViewModel() {
        this(StudySessionController.get());
    }

    protected StudyViewModel(@NonNull StudySessionController controller) {
        this.controller = controller;
    }

    // --------------------------------------------------------------- du lieu

    /** Phien hien tai; null khi khong co. */
    @NonNull
    public LiveData<StudySession> getSession() {
        return controller.getSession();
    }

    /** So giay hoc de hien thi, cap nhat moi giay khi dang STUDYING. */
    @NonNull
    public LiveData<Long> getDisplaySeconds() {
        return controller.getDisplaySeconds();
    }

    /** Loi gan nhat tu server. */
    @NonNull
    public LiveData<ApiException> getError() {
        return controller.getError();
    }

    /**
     * Phien hien tai (doc dong bo, khong qua LiveData).
     *
     * <p>Dung trong callback cam bien: can biet ngay co phien hay chua de
     * quyet dinh goi {@code face-down} hay cho response {@code start}.
     */
    @Nullable
    public StudySession currentSession() {
        return controller.currentSession();
    }

    public void clearError() {
        controller.clearError();
    }

    // --------------------------------------------------------------- hanh dong

    /** Bat dau phien {@code OUTSIDE_STUDY} (WAITING, chua tinh gio). */
    public void startOutsideStudy() {
        controller.startOutsideStudy();
    }

    /** Lay lai phien dang hoat dong (mo lai app sau khi bi kill). */
    public void refreshActive() {
        controller.refreshActive();
    }

    /** Lay lai phien chi khi dang khong dem gio va khong tao phien. */
    public void refreshActiveIfIdle() {
        controller.refreshActiveIfIdle();
    }

    /** Up may xuong: bat dau/tiep tuc tinh gio. */
    public void faceDown() {
        controller.faceDown();
    }

    /** Nhac may len: tam dung va cong don thoi gian. */
    public void pickUp() {
        controller.pickUp();
    }

    /** Ket thuc phien. */
    public void finish() {
        controller.finish();
    }

    /** Ngung dong ho + heartbeat khi roi han luong man hinh. */
    public void stopTimers() {
        controller.stopTimers();
    }
}
