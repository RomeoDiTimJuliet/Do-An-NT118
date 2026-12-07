package com.doan.studyy.features.statistics.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.features.statistics.data.DistributionRepository;

import java.time.LocalDate;

/**
 * Màn "Phân bổ thời gian": tổng thời gian của NGÀY đang chọn, 4 loại hoạt động
 * và 24 ô giờ. Số liệu từ {@code GET /study-sessions/statistics?date=}.
 */
public class DistributionViewModel extends StatisticsViewModel {

    private final DistributionRepository repository = new DistributionRepository();

    private final MutableLiveData<LocalDate> day = new MutableLiveData<>(LocalDate.now());
    private final MutableLiveData<Resource<StudyStatistics>> state = new MutableLiveData<>();

    private final LiveData<String> selectedDate =
            Transformations.map(day, d -> StatisticsPeriod.dayLabel(d, LocalDate.now()));

    private final LiveData<String> chartDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getDayTotalSeconds));

    private final LiveData<String> flashcardDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getDayFlashcardSeconds));

    private final LiveData<String> testDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getDayTestSeconds));

    private final LiveData<String> groupDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getDayGroupStudySeconds));

    private final LiveData<String> outsideDuration =
            Transformations.map(state, r -> format(r, StudyStatistics::getDayOutsideStudySeconds));

    private final LiveData<long[]> hourSeconds = Transformations.map(state, r ->
            r != null && r.isSuccess() && r.getData() != null
                    ? r.getData().getDayHourSeconds()
                    : new long[24]);

    public DistributionViewModel() {
    }

    public void load() {
        execute(repository.day(currentDay()), state);
    }

    public void previousDay() {
        day.setValue(StatisticsPeriod.shiftDay(currentDay(), -1, LocalDate.now()));
        load();
    }

    /** Không đi quá hôm nay vì chưa có dữ liệu. */
    public void nextDay() {
        LocalDate next = StatisticsPeriod.shiftDay(currentDay(), 1, LocalDate.now());
        if (next.equals(currentDay())) {
            return;
        }
        day.setValue(next);
        load();
    }

    /** Chọn một ngày từ lịch; ngày tương lai bị kẹp về hôm nay. */
    public void selectDay(@NonNull LocalDate picked) {
        LocalDate target = StatisticsPeriod.clampDay(picked, LocalDate.now());
        if (target.equals(currentDay())) {
            return;
        }
        day.setValue(target);
        load();
    }

    @NonNull
    public LocalDate currentDay() {
        LocalDate value = day.getValue();
        return value == null ? LocalDate.now() : value;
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

    /** 24 phần tử: giây học trong từng giờ 0..23 của ngày đang chọn. */
    public LiveData<long[]> getHourSeconds() {
        return hourSeconds;
    }
}
