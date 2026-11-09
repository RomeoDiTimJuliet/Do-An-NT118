package com.doan.studyy.features.statistics.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

// ViewModel managing data for study time average statistics
public class AverageViewModel extends StatisticsViewModel {

    private final MutableLiveData<String> selectedDate = new MutableLiveData<>("THÁNG 10 / 2026");
    private final MutableLiveData<String> dailyAverage = new MutableLiveData<>("04 giờ 25 phút");
    private final MutableLiveData<String> weeklyAverage = new MutableLiveData<>("05 giờ 55  phút");

    public AverageViewModel() {
    }

    // Returns selected month and year date label LiveData
    public LiveData<String> getSelectedDate() {
        return selectedDate;
    }

    // Returns daily average study time LiveData
    public LiveData<String> getDailyAverage() {
        return dailyAverage;
    }

    // Returns weekly average study time LiveData
    public LiveData<String> getWeeklyAverage() {
        return weeklyAverage;
    }
}
