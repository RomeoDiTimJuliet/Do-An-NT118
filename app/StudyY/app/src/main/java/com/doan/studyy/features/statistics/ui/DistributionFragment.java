package com.doan.studyy.features.statistics.ui;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S10StatisticsDistributionFragmentBinding;

import android.os.Bundle;
import android.view.View;
import android.content.Intent;

import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class DistributionFragment extends BaseScreenFragment {

    private S10StatisticsDistributionFragmentBinding binding;

    public DistributionFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S10StatisticsDistributionFragmentBinding.bind(view);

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

        //load dynamic distribution data into views
        getData();
    }

    //template method to bind dynamic time distribution data to UI views
    //the actual data from ViewModel and chart processing (hbc_statistics_distribution_24h) will be handled later
    private void getData() {
        binding.btnStatisticsDatePicker.setText(getSelectedMonthYear());
        binding.tvStatisticsChartDuration.setText(getChartDuration());
        binding.tvStatisticsFlashcardDuration.setText(getFlashcardDuration());
        binding.tvStatisticsTestDuration.setText(getTestDuration());
        binding.tvStatisticsGroupDuration.setText(getGroupDuration());
        binding.tvStatisticsOutsideDuration.setText(getOutsideDuration());

        //TODO: chart rendering for binding.hbcStatisticsDistribution24h and ViewModel data binding will be implemented later
    }

    //helper method to get selected month/year label from ViewModel (demo template)
    private String getSelectedMonthYear() {
        return "THÁNG 10 / 2026";
    }

    //helper method to get total 24h chart duration from ViewModel (demo template)
    private String getChartDuration() {
        return "2h 05p";
    }

    //helper method to get flashcard duration from ViewModel (demo template)
    private String getFlashcardDuration() {
        return "53 phút";
    }

    //helper method to get test practice duration from ViewModel (demo template)
    private String getTestDuration() {
        return "38 phút";
    }

    //helper method to get group study duration from ViewModel (demo template)
    private String getGroupDuration() {
        return "32 phút";
    }

    //helper method to get self-study outside app duration from ViewModel (demo template)
    private String getOutsideDuration() {
        return "2 phút";
    }
}
