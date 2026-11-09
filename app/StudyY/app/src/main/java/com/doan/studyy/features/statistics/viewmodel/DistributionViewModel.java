package com.doan.studyy.features.statistics.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

// ViewModel managing data for study time distribution statistics
public class DistributionViewModel extends StatisticsViewModel {

    private final MutableLiveData<String> selectedDate = new MutableLiveData<>("THÁNG 10 / 2026");
    private final MutableLiveData<String> chartDuration = new MutableLiveData<>("2h 05p");
    private final MutableLiveData<String> flashcardDuration = new MutableLiveData<>("53 phút");
    private final MutableLiveData<String> testDuration = new MutableLiveData<>("38 phút");
    private final MutableLiveData<String> groupDuration = new MutableLiveData<>("32 phút");
    private final MutableLiveData<String> outsideDuration = new MutableLiveData<>("2 phút");

    public DistributionViewModel() {
    }

    // Returns selected month and year date label LiveData
    public LiveData<String> getSelectedDate() {
        return selectedDate;
    }

    // Returns 24h distribution chart duration LiveData
    public LiveData<String> getChartDuration() {
        return chartDuration;
    }

    // Returns flashcard study duration LiveData
    public LiveData<String> getFlashcardDuration() {
        return flashcardDuration;
    }

    // Returns test practice duration LiveData
    public LiveData<String> getTestDuration() {
        return testDuration;
    }

    // Returns group study duration LiveData
    public LiveData<String> getGroupDuration() {
        return groupDuration;
    }

    // Returns outside self-study duration LiveData
    public LiveData<String> getOutsideDuration() {
        return outsideDuration;
    }
}
