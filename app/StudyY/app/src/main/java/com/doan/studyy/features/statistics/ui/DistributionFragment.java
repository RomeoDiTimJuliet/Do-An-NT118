package com.doan.studyy.features.statistics.ui;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S10StatisticsDistributionFragmentBinding;
import com.doan.studyy.features.statistics.viewmodel.DistributionViewModel;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class DistributionFragment extends StatisticsFragment {

    private S10StatisticsDistributionFragmentBinding binding;
    private DistributionViewModel distributionViewModel;

    public DistributionFragment() {
    }

    // Initialize UI, ViewModel, listeners, and observe LiveData directly
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S10StatisticsDistributionFragmentBinding.bind(view);
        distributionViewModel = new ViewModelProvider(this).get(DistributionViewModel.class);

        // Handle back navigation to Home screen
        binding.btnBack.setOnClickListener(v -> {
            boolean popped = NavHostFragment.findNavController(this).popBackStack(R.id.cl_home_root, false);
            if (!popped) {
                NavOptions options = new NavOptions.Builder()
                        .setPopUpTo(R.id.statistics_nav, true)
                        .setLaunchSingleTop(true)
                        .build();
                NavHostFragment.findNavController(this).navigate(R.id.home_nav, null, options);
            }
        });

        binding.btnStatisticsPrevMonth.setOnClickListener(v -> distributionViewModel.previousDay());
        binding.btnStatisticsNextMonth.setOnClickListener(v -> distributionViewModel.nextDay());
        binding.btnStatisticsDatePicker.setOnClickListener(v -> pickDay());

        setupChart(binding.hbcStatisticsDistribution24h);

        distributionViewModel.getSelectedDate().observe(getViewLifecycleOwner(), date ->
                binding.btnStatisticsDatePicker.setText(date));

        distributionViewModel.getChartDuration().observe(getViewLifecycleOwner(), duration ->
                binding.tvStatisticsChartDuration.setText(duration));

        distributionViewModel.getFlashcardDuration().observe(getViewLifecycleOwner(), duration ->
                binding.tvStatisticsFlashcardDuration.setText(duration));

        distributionViewModel.getTestDuration().observe(getViewLifecycleOwner(), duration ->
                binding.tvStatisticsTestDuration.setText(duration));

        distributionViewModel.getGroupDuration().observe(getViewLifecycleOwner(), duration ->
                binding.tvStatisticsGroupDuration.setText(duration));

        distributionViewModel.getOutsideDuration().observe(getViewLifecycleOwner(), duration ->
                binding.tvStatisticsOutsideDuration.setText(duration));

        distributionViewModel.getHourSeconds().observe(getViewLifecycleOwner(), this::showHours);

        distributionViewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                distributionViewModel.clearError();
            }
        });

        distributionViewModel.load();
    }

    /** Mở lịch để chọn ngày (tối đa hôm nay). */
    private void pickDay() {
        LocalDate current = distributionViewModel.currentDay();
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (picker, year, month, dayOfMonth) ->
                        distributionViewModel.selectDay(LocalDate.of(year, month + 1, dayOfMonth)),
                current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth());
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void setupChart(@NonNull BarChart chart) {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setTouchEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setNoDataText("");
        chart.getAxisLeft().setEnabled(false);
        chart.getAxisRight().setEnabled(false);
        chart.getXAxis().setEnabled(false);
        chart.setMinOffset(0f);
    }

    /** Vẽ 24 cột, mỗi cột là số phút học rơi vào giờ đó trong ngày đang chọn. */
    private void showHours(@Nullable long[] seconds) {
        if (binding == null || seconds == null) {
            return;
        }

        BarChart chart = binding.hbcStatisticsDistribution24h;

        List<BarEntry> entries = new ArrayList<>(seconds.length);
        for (int hour = 0; hour < seconds.length; hour++) {
            entries.add(new BarEntry(hour, seconds[hour] / 60f));
        }

        BarDataSet set = new BarDataSet(entries, "");
        set.setColor(ContextCompat.getColor(requireContext(), R.color.study_blue));
        set.setDrawValues(false);

        BarData data = new BarData(set);
        data.setBarWidth(0.8f);

        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getXAxis().setAxisMinimum(-0.5f);
        chart.getXAxis().setAxisMaximum(seconds.length - 0.5f);
        chart.setData(data);
        chart.setBackgroundColor(Color.TRANSPARENT);
        chart.invalidate();
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
