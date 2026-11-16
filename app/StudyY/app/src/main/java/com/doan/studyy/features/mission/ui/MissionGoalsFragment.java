package com.doan.studyy.features.mission.ui;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.databinding.S07MissionGoalsSheetBinding;
import com.doan.studyy.features.mission.viewmodel.MissionGoalsViewModel;

import java.time.LocalDate;
import java.util.List;

/**
 * Man hinh "Muc tieu hoc tap" (module 7), ban so luoc.
 *
 * <p>Chi gan view theo ID trong {@code docs/functions_spec.md} voi
 * {@link MissionGoalsViewModel}. Giao dien chi tiet (vuot tuan, vuot de
 * sua/xoa, mau o thu) de nguoi lam giao dien hoan thien.
 */
public final class MissionGoalsFragment extends BaseScreenFragment {

    private static final String[] TYPE_LABELS = {
            "Học Flashcard", "Luyện đề Test", "Thời gian tự học"
    };
    private static final StudyActivityType[] TYPE_VALUES = {
            StudyActivityType.FLASHCARD, StudyActivityType.TEST, StudyActivityType.OUTSIDE_STUDY
    };
    private static final String ROW_TAG = "mission_goal_row";

    private S07MissionGoalsSheetBinding binding;
    private MissionGoalsViewModel viewModel;

    private int typeIndex = 0;
    private int targetMinutes = 0;

    public MissionGoalsFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding = S07MissionGoalsSheetBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(MissionGoalsViewModel.class);

        setupType();
        setupTime();
        setupDays();

        binding.btnMissionPeriodDaily.setOnClickListener(v -> viewModel.setWeekly(false));
        binding.btnMissionPeriodWeekly.setOnClickListener(v -> viewModel.setWeekly(true));

        // Hai nut cung luu; "+" se mo man tao nhanh khi giao dien hoan thien.
        binding.btnMissionSave.setOnClickListener(v -> save());
        binding.btnMissionAddGoal.setOnClickListener(v -> save());

        binding.btnMissionRepeatHelp.setOnClickListener(v ->
                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle(R.string.dlg_mission_repeat_help_title)
                        .setMessage(R.string.dlg_mission_repeat_help_message)
                        .setPositiveButton(android.R.string.ok, null)
                        .show());

        viewModel.getSelectedDate().observe(getViewLifecycleOwner(), this::showDate);
        viewModel.getGoals().observe(getViewLifecycleOwner(), this::showGoals);
        viewModel.getSaveState().observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess()) {
                viewModel.load();
            }
        });
        viewModel.getDeleteState().observe(getViewLifecycleOwner(), r -> {
            if (r != null && r.isSuccess()) {
                viewModel.load();
            }
        });
        viewModel.getError().observe(getViewLifecycleOwner(), error -> {
            if (error != null) {
                Toast.makeText(requireContext(), error.getUserMessage(), Toast.LENGTH_LONG).show();
                viewModel.clearError();
            }
        });

        viewModel.load();
    }

    private void setupType() {
        binding.actvMissionType.setAdapter(new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_dropdown_item_1line, TYPE_LABELS));
        binding.actvMissionType.setText(TYPE_LABELS[typeIndex], false);
        binding.actvMissionType.setOnItemClickListener((parent, v, position, id) -> typeIndex = position);
    }

    private void setupTime() {
        showTime();
        binding.btnMissionIncreaseTime.setOnClickListener(v -> setMinutes(targetMinutes + 60));
        binding.btnMissionDecreaseTime.setOnClickListener(v -> setMinutes(targetMinutes - 60));

        TextView[] presets = {
                binding.btnMissionPreset1h, binding.btnMissionPreset2h, binding.btnMissionPreset3h,
                binding.btnMissionPreset4h, binding.btnMissionPreset5h, binding.btnMissionPreset6h
        };
        for (int i = 0; i < presets.length; i++) {
            final int hours = i + 1;
            presets[i].setOnClickListener(v -> setMinutes(hours * 60));
        }
    }

    private void setupDays() {
        TextView[] days = dayViews();
        for (int i = 0; i < days.length; i++) {
            final int offset = i;
            days[i].setOnClickListener(v -> {
                LocalDate current = viewModel.getSelectedDate().getValue();
                if (current != null) {
                    viewModel.selectDate(MissionGoalsViewModel.mondayOf(current).plusDays(offset));
                }
            });
        }
    }

    private TextView[] dayViews() {
        return new TextView[]{
                binding.btnMissionDayMon, binding.btnMissionDayTue, binding.btnMissionDayWed,
                binding.btnMissionDayThu, binding.btnMissionDayFri, binding.btnMissionDaySat,
                binding.btnMissionDaySun
        };
    }

    private void setMinutes(int minutes) {
        targetMinutes = Math.max(0, Math.min(24 * 60, minutes));
        showTime();
    }

    private void showTime() {
        binding.tvMissionTargetTime.setText(String.format(
                java.util.Locale.getDefault(), "%02d giờ %02d phút",
                targetMinutes / 60, targetMinutes % 60));
    }

    private void showDate(@Nullable LocalDate date) {
        if (date == null) {
            return;
        }
        binding.btnMissionMonth.setText(String.format(
                java.util.Locale.getDefault(), "THÁNG %d / %d",
                date.getMonthValue(), date.getYear()));

        LocalDate monday = MissionGoalsViewModel.mondayOf(date);
        LocalDate today = LocalDate.now();
        TextView[] days = dayViews();
        for (int i = 0; i < days.length; i++) {
            LocalDate day = monday.plusDays(i);
            boolean past = day.isBefore(today);
            days[i].setEnabled(!past);
            days[i].setAlpha(past ? 0.4f : 1f);
            days[i].setSelected(day.equals(date));
        }
        viewModel.loadWeek();
    }

    private void showGoals(@Nullable Resource<List<StudyGoal>> resource) {
        ViewGroup list = (ViewGroup) binding.btnMissionEmptyState.getParent();
        for (int i = list.getChildCount() - 1; i >= 0; i--) {
            if (ROW_TAG.equals(list.getChildAt(i).getTag())) {
                list.removeViewAt(i);
            }
        }

        if (resource == null || !resource.isSuccess() || resource.getData() == null) {
            return;
        }

        List<StudyGoal> goals = resource.getData();
        binding.btnMissionEmptyState.setVisibility(goals.isEmpty() ? View.VISIBLE : View.GONE);

        for (StudyGoal goal : goals) {
            TextView row = new TextView(requireContext());
            row.setTag(ROW_TAG);
            row.setPadding(0, 16, 0, 16);
            row.setText(describe(goal));
            // Cham lau de xoa; vuot trai/phai theo spec se do nguoi lam giao dien bo sung.
            row.setOnLongClickListener(v -> {
                viewModel.delete(goal.getId());
                return true;
            });
            list.addView(row);
        }
    }

    @NonNull
    private static String describe(@NonNull StudyGoal goal) {
        String name = TYPE_LABELS[0];
        for (int i = 0; i < TYPE_VALUES.length; i++) {
            if (TYPE_VALUES[i] == goal.getGoalType()) {
                name = TYPE_LABELS[i];
            }
        }
        return name + ": " + DurationFormat.shortDuration(goal.getProgressSeconds())
                + " / " + DurationFormat.shortDuration(goal.getTargetSeconds())
                + " (" + goal.getProgressPercent() + "%)";
    }

    private void save() {
        int count = 0;
        CharSequence quantity = binding.etMissionQuantity.getText();
        if (quantity != null && quantity.length() > 0) {
            try {
                count = Integer.parseInt(quantity.toString().trim());
            } catch (NumberFormatException ignored) {
                count = 0;
            }
        }
        viewModel.create(
                TYPE_VALUES[typeIndex],
                targetMinutes * 60L,
                count,
                binding.swMissionRepeat.isChecked()
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
