package com.doan.studyy.features.statistics.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.model.StudyStatistics;

import java.time.YearMonth;
import java.time.ZoneId;

public abstract class StatisticsRepository extends BaseRepository {
    public StatisticsRepository() {
        super();
    }

    /** Số liệu ngày và tuần của {@code date}; tháng chứa ngày đó đi kèm để máy chủ giữ nguyên hợp đồng cũ. */
    @NonNull
    protected ApiCall<StudyStatistics> statisticsOfDay(@NonNull java.time.LocalDate date) {
        return ApiClient.get().api().studyStatistics(
                YearMonth.from(date).toString(),
                ZoneId.systemDefault().getId(),
                date.toString());
    }

    /** {@code GET /study-sessions/statistics} cho một tháng, cắt theo múi giờ của máy. */
    @NonNull
    protected ApiCall<StudyStatistics> statisticsOf(@NonNull YearMonth month) {
        return ApiClient.get().api()
                .studyStatistics(month.toString(), ZoneId.systemDefault().getId());
    }
}
