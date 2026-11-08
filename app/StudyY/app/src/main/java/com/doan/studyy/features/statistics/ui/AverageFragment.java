package com.doan.studyy.features.statistics.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S10StatisticsAverageFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class AverageFragment extends BaseScreenFragment {

    private S10StatisticsAverageFragmentBinding binding;

    public AverageFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S10StatisticsAverageFragmentBinding.bind(view);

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

        //load dynamic average statistics data into views
        getData();
    }

    //template method to bind dynamic average time data to UI views
    //the actual data from ViewModel and chart processing (bc_statistics_recent_days) will be handled later
    private void getData() {
        binding.btnStatisticsDatePicker.setText(getSelectedMonthYear());
        binding.tvStatisticsDailyAverage.setText(getDailyAverage());
        binding.tvStatisticsWeeklyAverage.setText(getWeeklyAverage());

        //TODO: chart rendering for binding.bcStatisticsRecentDays and ViewModel data binding will be implemented later
    }

    //helper method to get selected month/year label from ViewModel (demo template)
    private String getSelectedMonthYear() {
        return "THÁNG 10 / 2026";
    }

    //helper method to get daily average study time from ViewModel (demo template)
    private String getDailyAverage() {
        return "04 giờ 25 phút";
    }

    //helper method to get weekly average study time from ViewModel (demo template)
    private String getWeeklyAverage() {
        return "05 giờ 55  phút";
    }
}
