package com.doan.studyy.features.home.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S02HomeFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class HomeFragment extends BaseScreenFragment {

    private S02HomeFragmentBinding binding;

    public HomeFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S02HomeFragmentBinding.bind(view);

        //load dynamic data into home screen views
        //this state is not taking from the viewmodel yet, just demo
        getData();
    }

    //get all dynamic data for the home screen and bind to views
    //the actual data will be fetched from the Viewmodel later
    private void getData() {
        binding.tvHomeSubtitle.setText(getSubtitleGreeting());
        binding.btnHomeAvatar.setText(getAvatarInitials());
        binding.tvHomeTodayTimer.setText(getTodayStudyTimer());
        binding.tvHomeTodayGoal.setText(getTodayGoalText());
        binding.tvHomeAverageTimeValue.setText(getAverageStudyTime());
    }

    //get the greeting subtitle based on current time and username from the Viewmodel
    //this state is not taking from the viewmodel yet, just demo
    private String getSubtitleGreeting() {
        String greeting = "Chào buổi sáng, Nguyên!";
        return greeting;
    }

    //get the user avatar initials from the Viewmodel
    //this state is not taking from the viewmodel yet, just demo
    private String getAvatarInitials() {
        String initials = "ĐN";
        return initials;
    }

    //get the today study timer value from the Viewmodel
    //this state is not taking from the viewmodel yet, just demo
    private String getTodayStudyTimer() {
        String todayTimer = "13:18:36";
        return todayTimer;
    }

    //get the daily study goal text from the Viewmodel
    //this state is not taking from the viewmodel yet, just demo
    private String getTodayGoalText() {
        String todayGoal = "Mục tiêu: 2 giờ / ngày";
        return todayGoal;
    }

    //get the average study time per day in this month from the Viewmodel
    //this state is not taking from the viewmodel yet, just demo
    private String getAverageStudyTime() {
        String averageTime = "01 giờ 48 phút";
        return averageTime;
    }
}
