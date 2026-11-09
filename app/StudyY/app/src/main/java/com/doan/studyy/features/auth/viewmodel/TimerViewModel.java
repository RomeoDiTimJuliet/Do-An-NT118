package com.doan.studyy.features.auth.viewmodel;

import android.os.CountDownTimer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.base.BaseViewModel;

public class TimerViewModel extends BaseViewModel {

    private final MutableLiveData<Integer> timeLeft = new MutableLiveData<>(60);
    private final MutableLiveData<Boolean> isTimerRunning = new MutableLiveData<>(false);
    private CountDownTimer countDownTimer;

    // Returns remaining seconds LiveData
    public LiveData<Integer> getTimeLeft() { return timeLeft; }

    // Returns timer running state LiveData
    public LiveData<Boolean> getIsTimerRunning() { return isTimerRunning; }

    // Starts the 60-second countdown timer if not already running
    public void startTimer() {
        if (Boolean.TRUE.equals(isTimerRunning.getValue())) return;
        if (countDownTimer != null) countDownTimer.cancel();
        isTimerRunning.setValue(true);
        timeLeft.setValue(60);
        countDownTimer = new CountDownTimer(60000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeft.setValue(Math.max(1, (int) Math.ceil(millisUntilFinished / 1000.0)));
            }

            @Override
            public void onFinish() {
                timeLeft.setValue(0);
                isTimerRunning.setValue(false);
            }
        }.start();
    }

    // Cancels and resets the timer to 60 seconds
    public void resetTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        isTimerRunning.setValue(false);
        timeLeft.setValue(60);
    }

    // Cleans up the timer when ViewModel is destroyed
    @Override
    protected void onCleared() {
        super.onCleared();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}
