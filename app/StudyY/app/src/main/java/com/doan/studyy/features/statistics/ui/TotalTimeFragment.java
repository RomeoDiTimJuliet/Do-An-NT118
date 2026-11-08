package com.doan.studyy.features.statistics.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S10StatisticsTotalTimeFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class TotalTimeFragment extends BaseScreenFragment {

    private S10StatisticsTotalTimeFragmentBinding binding;

    public TotalTimeFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S10StatisticsTotalTimeFragmentBinding.bind(view);

        //handle back button to pop back stack to the Home screen
        binding.btnStatisticsBack.setOnClickListener(v -> {
            boolean popped = NavHostFragment.findNavController(this).popBackStack(R.id.cl_home_root, false);
            if (!popped) {
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.statistics_nav, true)
                        .setLaunchSingleTop(true)
                        .build();
                NavHostFragment.findNavController(this).navigate(R.id.home_nav, null, options);
            }
        });

        //load dynamic statistics data into views
        getData();
    }

    //template method to bind dynamic time data to UI views
    //the actual data will be fetched from ViewModel later
    private void getData() {
        binding.tvStatisticsTodayTotalTime.setText(getTodayTotalTime());
        binding.tvStatisticsDailyAverageTime.setText(getDailyAverageTime());
        binding.tvStatisticsFlashcardTime.setText(getFlashcardTime());
        binding.tvStatisticsTestTime.setText(getTestTime());
        binding.tvStatisticsGroupTime.setText(getGroupTime());
        binding.tvStatisticsOutsideTime.setText(getOutsideTime());
    }

    //helper method to get today's total study time from ViewModel (demo template)
    private String getTodayTotalTime() {
        return "02 giờ 05 phút";
    }

    //helper method to get daily average study time in this month from ViewModel (demo template)
    private String getDailyAverageTime() {
        return "01 giờ 48 phút";
    }

    //helper method to get flashcard usage time from ViewModel (demo template)
    private String getFlashcardTime() {
        return "53 phút";
    }

    //helper method to get test practice usage time from ViewModel (demo template)
    private String getTestTime() {
        return "38 phút";
    }

    //helper method to get group study usage time from ViewModel (demo template)
    private String getGroupTime() {
        return "32 phút";
    }

    //helper method to get self-study outside app usage time from ViewModel (demo template)
    private String getOutsideTime() {
        return "2 phút";
    }
}
