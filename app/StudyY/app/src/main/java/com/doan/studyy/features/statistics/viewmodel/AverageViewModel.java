package com.doan.studyy.features.statistics.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.features.statistics.data.AverageRepository;

import java.time.YearMonth;

/**
 * Màn "Trung bình": trung bình ngày và tuần của tháng đang chọn, cùng biểu
 * đồ 7 ngày gần nhất. Số liệu từ {@code GET /study-sessions/statistics}.
 */
public class AverageViewModel extends StatisticsViewModel {

    private final AverageRepository repository = new AverageRepository();

    private final MutableLiveData<YearMonth> month = new MutableLiveData<>(YearMonth.now());
    private final MutableLiveData<Resource<StudyStatistics>> state = new MutableLiveData<>();

    private final LiveData<String> selectedDate =
            Transformations.map(month, StatisticsFormat::monthLabel);

    private final LiveData<String> dailyAverage =
            Transformations.map(state, r -> format(r, StudyStatistics::getDailyAverageSeconds));

    private final LiveData<String> weeklyAverage =
            Transformations.map(state, r -> format(r, StudyStatistics::getWeeklyAverageSeconds));

    private final LiveData<long[]> recentDays = Transformations.map(state, r ->
            r != null && r.isSuccess() && r.getData() != null
                    ? r.getData().getLast7DaysSeconds()
                    : new long[7]);

    public AverageViewModel() {
    }

    public void load() {
        execute(repository.statistics(currentMonth()), state);
    }

    public void previousMonth() {
        month.setValue(currentMonth().minusMonths(1));
        load();
    }

    public void nextMonth() {
        YearMonth next = currentMonth().plusMonths(1);
        if (next.isAfter(YearMonth.now())) {
            return;
        }
        month.setValue(next);
        load();
    }

    public void resetToCurrentMonth() {
        if (currentMonth().equals(YearMonth.now())) {
            return;
        }
        month.setValue(YearMonth.now());
        load();
    }

    @NonNull
    private YearMonth currentMonth() {
        YearMonth value = month.getValue();
        return value == null ? YearMonth.now() : value;
    }

    private interface SecondsSelector {
        long select(@NonNull StudyStatistics stats);
    }

    @NonNull
    private static String format(
            @Nullable Resource<StudyStatistics> resource,
            @NonNull SecondsSelector selector
    ) {
        if (resource == null || !resource.isSuccess() || resource.getData() == null) {
            return TotalTimeViewModel.PLACEHOLDER;
        }
        return TotalTimeViewModel.format(selector.select(resource.getData()));
    }

    public LiveData<String> getSelectedDate() {
        return selectedDate;
    }

    public LiveData<String> getDailyAverage() {
        return dailyAverage;
    }

    public LiveData<String> getWeeklyAverage() {
        return weeklyAverage;
    }

    /** 7 phần tử: giây học mỗi ngày, từ 6 ngày trước đến hôm nay. */
    public LiveData<long[]> getRecentDays() {
        return recentDays;
    }
}
