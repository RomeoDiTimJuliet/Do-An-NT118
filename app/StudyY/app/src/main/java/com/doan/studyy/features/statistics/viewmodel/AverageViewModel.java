package com.doan.studyy.features.statistics.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.features.statistics.data.AverageRepository;

import java.time.LocalDate;

/**
 * Màn "Trung bình": tuần đang chọn (T2..CN): trung bình mỗi ngày, tổng cả tuần và biểu
 * đồ 7 cột. Số liệu từ {@code GET /study-sessions/statistics?date=}.
 */
public class AverageViewModel extends StatisticsViewModel {

    private final AverageRepository repository = new AverageRepository();

    /** Thứ Hai của tuần đang chọn. */
    private final MutableLiveData<LocalDate> week =
            new MutableLiveData<>(StatisticsPeriod.weekStart(LocalDate.now()));
    private final MutableLiveData<Resource<StudyStatistics>> state = new MutableLiveData<>();

    private final LiveData<String> selectedDate =
            Transformations.map(week, w -> StatisticsPeriod.weekLabel(w, LocalDate.now()));

    private final LiveData<String> dailyAverage =
            Transformations.map(state, r -> format(r, StudyStatistics::getWeekDailyAverageSeconds));

    private final LiveData<String> weeklyAverage =
            Transformations.map(state, r -> format(r, StudyStatistics::getWeekTotalSeconds));

    private final LiveData<long[]> recentDays = Transformations.map(state, r ->
            r != null && r.isSuccess() && r.getData() != null
                    ? r.getData().getWeekDaySeconds()
                    : new long[7]);

    public AverageViewModel() {
    }

    public void load() {
        execute(repository.week(currentWeek()), state);
    }

    public void previousWeek() {
        week.setValue(StatisticsPeriod.shiftWeek(currentWeek(), -1, LocalDate.now()));
        load();
    }

    /** Không đi quá tuần hiện tại vì chưa có dữ liệu. */
    public void nextWeek() {
        LocalDate next = StatisticsPeriod.shiftWeek(currentWeek(), 1, LocalDate.now());
        if (next.equals(currentWeek())) {
            return;
        }
        week.setValue(next);
        load();
    }

    /** Chọn một ngày bất kỳ từ lịch: lấy tuần chứa ngày đó (không quá tuần hiện tại). */
    public void selectDayInWeek(@NonNull LocalDate picked) {
        LocalDate target = StatisticsPeriod.weekStart(
                StatisticsPeriod.clampDay(picked, LocalDate.now()));
        if (target.equals(currentWeek())) {
            return;
        }
        week.setValue(target);
        load();
    }

    /** Thứ Hai của tuần đang chọn. */
    @NonNull
    public LocalDate currentWeek() {
        LocalDate value = week.getValue();
        return value == null ? StatisticsPeriod.weekStart(LocalDate.now()) : value;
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

    /** 7 phần tử T2..CN: giây học mỗi ngày của tuần đang chọn. */
    public LiveData<long[]> getRecentDays() {
        return recentDays;
    }
}
