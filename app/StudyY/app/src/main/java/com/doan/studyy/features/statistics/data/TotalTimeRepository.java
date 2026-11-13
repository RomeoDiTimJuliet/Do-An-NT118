package com.doan.studyy.features.statistics.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.model.StudyStatistics;

/**
 * Nguon so lieu thoi gian hoc cho man Thong ke va man Trang chu.
 *
 * <p>Du lieu den tu {@code GET /study-sessions/statistics}: server cong cac
 * segment da dong cua thang nay, cong them segment dang mo, roi cat moc ngay
 * theo mui gio nguoi dung. App khong tu cong tu danh sach phien — vua khong co
 * endpoint liet ke, vua de sai khi mot phien di qua nua dem.
 *
 * <p>Ke thua {@link StatisticsRepository} de giu dung vi tri tang trong cau
 * truc du an (repository theo feature, khong goi thang ApiClient tu ViewModel).
 */
public class TotalTimeRepository extends StatisticsRepository {

    public TotalTimeRepository() {
        super();
    }

    /**
     * So lieu thoi gian hoc hom nay va ca thang cua nguoi dang dang nhap.
     *
     * <p>Loi xay ra khi: chua dang nhap (401), mat mang, hoac study service
     * dang khoi dong lai (503 tu proxy). Ca ba deu la loi that, ViewModel se
     * hien thong bao thay vi am tham hien so 0 gay hieu nham.
     */
    @NonNull
    public ApiCall<StudyStatistics> statistics() {
        return ApiClient.get().api().studyStatistics();
    }
}
