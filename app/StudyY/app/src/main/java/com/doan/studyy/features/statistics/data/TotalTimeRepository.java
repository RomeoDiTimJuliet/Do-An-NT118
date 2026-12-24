package com.doan.studyy.features.statistics.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.model.StudyStatistics;

/**
 * Nguồn số liệu thời gian học cho màn Thống kê và màn Trang chủ.
 *
 * <p>Dữ liệu đến từ {@code GET /study-sessions/statistics}: server cộng các
 * segment đã đóng của tháng này, cộng thêm segment đang mở, rồi cắt mốc ngày
 * theo múi giờ người dùng. App không tự cộng từ danh sách phiên — vừa không có
 * endpoint liệt kê, vừa dễ sai khi một phiên đi qua nửa đêm.
 *
 * <p>Kế thừa {@link StatisticsRepository} để giữ đúng vị trí tầng trong cấu
 * trúc dự án (repository theo feature, không gọi thẳng ApiClient từ ViewModel).
 */
public class TotalTimeRepository extends StatisticsRepository {

    public TotalTimeRepository() {
        super();
    }

    /**
     * Số liệu thời gian học hôm nay và cả tháng của người đang đăng nhập.
     *
     * <p>Lỗi xảy ra khi: chưa đăng nhập (401), mất mạng, hoặc study service
     * đang khởi động lại (503 từ proxy). Cả ba đều là lỗi thật, ViewModel sẽ
     * hiện thông báo thay vì âm thầm hiện số 0 gây hiểu nhầm.
     */
    @NonNull
    public ApiCall<StudyStatistics> statistics() {
        return ApiClient.get().api().studyStatistics();
    }
}
