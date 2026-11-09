package com.doan.studyy.features.study.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudySession;

/**
 * Boc cac endpoint {@code /study-sessions/**}.
 *
 * <p>Tat ca di qua auth service (proxy), dung chung access token voi phan auth.
 * Study service that van chi nghe {@code 127.0.0.1:8082}.
 *
 * <p>Khong co {@code sessionId} duoc luu o day: phien hien tai luon do server
 * quyet dinh ({@link #active()}), nen app mo lai sau khi bi kill van tim lai
 * duoc phien dang hoc.
 */
public class StudyRepository extends BaseRepository {

    public StudyRepository() {
        super();
    }

    /**
     * Bat dau phien. Idempotent: da co phien dang hoat dong thi server tra lai
     * chinh phien do, khong tao phien moi.
     */
    @NonNull
    public ApiCall<StudySession> start(@NonNull StudyActivityType type) {
        return ApiClient.get().api().startStudySession(type);
    }

    /** Ket thuc phien va chot so giay. Idempotent. */
    @NonNull
    public ApiCall<StudySession> end(long sessionId) {
        return ApiClient.get().api().endStudySession(sessionId);
    }

    /** Bao server "toi van dang hoc" — goi moi 45 giay khi app con mo. */
    @NonNull
    public ApiCall<StudySession> heartbeat(long sessionId) {
        return ApiClient.get().api().heartbeat(sessionId);
    }

    /** Heartbeat khi khong nho id; {@code null} neu khong co phien. */
    @NonNull
    public ApiCall<StudySession> heartbeatActive() {
        return ApiClient.get().api().heartbeatActive();
    }

    /** Phien dang hoat dong; {@code null} neu khong co. */
    @NonNull
    public ApiCall<StudySession> active() {
        return ApiClient.get().api().activeStudySession();
    }

    /** Up dien thoai xuong: bat dau (hoac tiep tuc) tinh gio. */
    @NonNull
    public ApiCall<StudySession> faceDown(long sessionId) {
        return ApiClient.get().api().faceDown(sessionId);
    }

    /** Nhac dien thoai len: tam dung va cong don thoi gian. */
    @NonNull
    public ApiCall<StudySession> pickUp(long sessionId) {
        return ApiClient.get().api().pickUp(sessionId);
    }

    /** Phien {@code OUTSIDE_STUDY} dang hoat dong; {@code null} neu khong co. */
    @NonNull
    public ApiCall<StudySession> activeOutsideStudy() {
        return ApiClient.get().api().activeOutsideStudy();
    }
}
