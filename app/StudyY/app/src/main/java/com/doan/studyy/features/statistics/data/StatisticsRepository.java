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

    /** {@code GET /study-sessions/statistics} cho một tháng, cắt theo múi giờ của máy. */
    @NonNull
    protected ApiCall<StudyStatistics> statisticsOf(@NonNull YearMonth month) {
        return ApiClient.get().api()
                .studyStatistics(month.toString(), ZoneId.systemDefault().getId());
    }
}
