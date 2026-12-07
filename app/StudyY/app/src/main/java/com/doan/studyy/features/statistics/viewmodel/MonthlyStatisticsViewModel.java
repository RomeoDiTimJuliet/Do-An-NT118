package com.doan.studyy.features.statistics.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.features.statistics.data.DistributionRepository;

import java.time.YearMonth;

/**
 * Thống kê theo THÁNG đang chọn, dùng cho hai màn Flashcard và Luyện đề. Số liệu từ
 * {@code GET /study-sessions/statistics?month=}.
 */
public class MonthlyStatisticsViewModel extends StatisticsViewModel {

    private final DistributionRepository repository = new DistributionRepository();

    private final MutableLiveData<YearMonth> month = new MutableLiveData<>(YearMonth.now());
    private final MutableLiveData<Resource<StudyStatistics>> state = new MutableLiveData<>();

    private final LiveData<String> selectedDate =
            Transformations.map(month, StatisticsFormat::monthLabel);

    public MonthlyStatisticsViewModel() {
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

    public LiveData<Resource<StudyStatistics>> getState() {
        return state;
    }

    public LiveData<String> getSelectedDate() {
        return selectedDate;
    }
}
