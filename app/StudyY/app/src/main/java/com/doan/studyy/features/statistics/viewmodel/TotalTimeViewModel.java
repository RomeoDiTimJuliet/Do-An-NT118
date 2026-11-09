package com.doan.studyy.features.statistics.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

// ViewModel managing data for total study time statistics
public class TotalTimeViewModel extends StatisticsViewModel {

    private final MutableLiveData<String> todayTotalTime = new MutableLiveData<>("02 giờ 05 phút");
    private final MutableLiveData<String> dailyAverageTime = new MutableLiveData<>("01 giờ 48 phút");
    private final MutableLiveData<String> flashcardTime = new MutableLiveData<>("53 phút");
    private final MutableLiveData<String> testTime = new MutableLiveData<>("38 phút");
    private final MutableLiveData<String> groupTime = new MutableLiveData<>("32 phút");
    private final MutableLiveData<String> outsideTime = new MutableLiveData<>("2 phút");

    public TotalTimeViewModel() {
    }

    // Returns today total study time LiveData
    public LiveData<String> getTodayTotalTime() {
        return todayTotalTime;
    }

    // Returns daily average study time LiveData
    public LiveData<String> getDailyAverageTime() {
        return dailyAverageTime;
    }

    // Returns flashcard usage time LiveData
    public LiveData<String> getFlashcardTime() {
        return flashcardTime;
    }

    // Returns test practice time LiveData
    public LiveData<String> getTestTime() {
        return testTime;
    }

    // Returns group study time LiveData
    public LiveData<String> getGroupTime() {
        return groupTime;
    }

    // Returns outside self-study time LiveData
    public LiveData<String> getOutsideTime() {
        return outsideTime;
    }
}
