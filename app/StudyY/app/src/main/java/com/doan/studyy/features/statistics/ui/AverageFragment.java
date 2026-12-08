package com.doan.studyy.features.statistics.ui;

import android.app.DatePickerDialog;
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
import com.doan.studyy.databinding.S10StatisticsAverageFragmentBinding;
import com.doan.studyy.features.statistics.viewmodel.AverageViewModel;
import com.doan.studyy.features.statistics.viewmodel.StatisticsFormat;
import com.doan.studyy.features.statistics.viewmodel.StatisticsPeriod;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class AverageFragment extends StatisticsFragment {

    private S10StatisticsAverageFragmentBinding binding;
    private AverageViewModel averageViewModel;

    public AverageFragment() {
    }

    // Initialize UI, ViewModel, listeners, and observe LiveData directly
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S10StatisticsAverageFragmentBinding.bind(view);
        averageViewModel = new ViewModelProvider(this).get(AverageViewModel.class);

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

        binding.btnStatisticsPrevMonth.setOnClickListener(v -> averageViewModel.previousWeek());
        binding.btnStatisticsNextMonth.setOnClickListener(v -> averageViewModel.nextWeek());
        binding.btnStatisticsDatePicker.setOnClickListener(v -> pickWeek());

        setupChart(binding.bcStatisticsRecentDays);

        averageViewModel.getSelectedDate().observe(getViewLifecycleOwner(), date ->
                binding.btnStatisticsDatePicker.setText(date));

        averageViewModel.getDailyAverage().observe(getViewLifecycleOwner(), avg ->
                binding.tvStatisticsDailyAverage.setText(avg));

        averageViewModel.getWeeklyAverage().observe(getViewLifecycleOwner(), avg ->
                binding.tvStatisticsWeeklyAverage.setText(avg));

        averageViewModel.getRecentDays().observe(getViewLifecycleOwner(), this::showDays);

        averageViewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                averageViewModel.clearError();
            }
        });

        averageViewModel.load();
    }

    /** Mở lịch: chọn ngày bất kỳ, màn hiện tuần (T2..CN) chứa ngày đó. */
    private void pickWeek() {
        LocalDate current = averageViewModel.currentWeek();
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (picker, year, month, dayOfMonth) ->
                        averageViewModel.selectDayInWeek(LocalDate.of(year, month + 1, dayOfMonth)),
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
        chart.getAxisRight().setEnabled(false);
        chart.getAxisLeft().setEnabled(false);

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setGranularity(1f);
        x.setLabelCount(7);
        x.setTextColor(ContextCompat.getColor(requireContext(), R.color.study_muted));
        x.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return StatisticsPeriod.weekdayAxisLabel(Math.round(value));
            }
        });
    }

    /** Vẽ 7 cột T2..CN của tuần đang chọn; nhãn trên cột là thời gian học của ngày đó. */
    private void showDays(@Nullable long[] seconds) {
        if (binding == null || seconds == null) {
            return;
        }

        BarChart chart = binding.bcStatisticsRecentDays;

        List<BarEntry> entries = new ArrayList<>(seconds.length);
        for (int i = 0; i < seconds.length; i++) {
            entries.add(new BarEntry(i, seconds[i]));
        }

        BarDataSet set = new BarDataSet(entries, "");
        set.setColor(ContextCompat.getColor(requireContext(), R.color.study_blue));
        set.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.study_navy));
        set.setValueTextSize(10f);
        set.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return StatisticsFormat.chartLabel(Math.round(value));
            }
        });

        BarData data = new BarData(set);
        data.setBarWidth(0.6f);

        chart.getAxisLeft().setAxisMinimum(0f);
        chart.setData(data);
        chart.invalidate();
    }

    // Clear view binding reference when view is destroyed
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
