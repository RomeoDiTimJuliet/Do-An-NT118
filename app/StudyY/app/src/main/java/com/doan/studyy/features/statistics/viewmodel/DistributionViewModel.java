package com.doan.studyy.features.statistics.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.features.statistics.data.DistributionRepository;

import java.time.YearMonth;

/**
 * Màn "Phân bổ thời gian": tổng thời gian của tháng đang chọn, 4 loại hoạt động
 * và 24 ô giờ. Số liệu từ {@code GET /study-sessions/statistics}.
 */
public class DistributionViewModel extends StatisticsViewModel {

    private final DistributionRepository repository = new DistributionRepository();

    private final MutableLiveData<YearMonth> month = new MutableLiveData<>(YearMonth.now());
    private final MutableLiveData<Resource<StudyStatistics>> state = new MutableLiveData<>();

    private final LiveData<String> selectedDate =
            Transformations.map(month, StatisticsFormat::monthLabel);

    private final LiveData<String> chartDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getMonthTotalSeconds));

    private final LiveData<String> flashcardDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getMonthFlashcardSeconds));

    private final LiveData<String> testDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getMonthTestSeconds));

    private final LiveData<String> groupDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getMonthGroupStudySeconds));

    private final LiveData<String> outsideDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getMonthOutsideStudySeconds));

    private final LiveData<long[]> hourSeconds = Transformations.map(state, r ->
            r != null && r.isSuccess() && r.getData() != null
                    ? r.getData().getMonthHourSeconds()
                    : new long[24]);

    public DistributionViewModel() {
    }

    public void load() {
        execute(repository.statistics(currentMonth()), state);
    }

    public void previousMonth() {
        month.setValue(currentMonth().minusMonths(1));
        load();
    }

    /** Không đi quá tháng hiện tại vì chưa có dữ liệu. */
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

    public LiveData<Resource<StudyStatistics>> getState() {
        return state;
    }

    public LiveData<String> getSelectedDate() {
        return selectedDate;
    }

    public LiveData<String> getChartDuration() {
        return chartDuration;
    }

    public LiveData<String> getFlashcardDuration() {
        return flashcardDuration;
    }

    public LiveData<String> getTestDuration() {
        return testDuration;
    }

    public LiveData<String> getGroupDuration() {
        return groupDuration;
    }

    public LiveData<String> getOutsideDuration() {
        return outsideDuration;
    }

    /** 24 phần tử: giây học trong từng giờ 0..23 của tháng đang chọn. */
    public LiveData<long[]> getHourSeconds() {
        return hourSeconds;
    }
}
