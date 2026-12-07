package com.doan.studyy.features.statistics.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.model.StudyStatistics;

import java.time.YearMonth;

public class DistributionRepository extends StatisticsRepository {
    public DistributionRepository() {
        super();
    }

    @NonNull
    public ApiCall<StudyStatistics> statistics(@NonNull YearMonth month) {
        return statisticsOf(month);
    }

    @NonNull
    public ApiCall<StudyStatistics> day(@NonNull java.time.LocalDate date) {
        return statisticsOfDay(date);
    }
}
