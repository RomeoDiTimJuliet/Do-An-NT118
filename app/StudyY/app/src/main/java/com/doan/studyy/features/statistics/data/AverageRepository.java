package com.doan.studyy.features.statistics.data;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.model.StudyStatistics;

import java.time.YearMonth;

public class AverageRepository extends StatisticsRepository {
    public AverageRepository() {
        super();
    }

    @NonNull
    public ApiCall<StudyStatistics> statistics(@NonNull YearMonth month) {
        return statisticsOf(month);
    }

    @NonNull
    public ApiCall<StudyStatistics> week(@NonNull java.time.LocalDate dayInWeek) {
        return statisticsOfDay(dayInWeek);
    }
}
