package com.doan.studyy.features.calendar.ui;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S06CalendarRecurrenceFragmentBinding;
import com.doan.studyy.features.calendar.data.CalendarEvent;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Man hinh chon kieu lap (module 6).
 *
 * <p>Ba tab (hang ngay / hang tuan / tuy chon) va bay chip thu. Chip chi co tac
 * dung voi kieu "tuy chon"; khi chon "hang ngay" / "hang tuan" thi khu vuc chip
 * duoc lam mo de nguoi dung thay lua chon nao dang co hieu luc.
 *
 * <p>Ket qua tra ve man hinh truoc qua {@code savedStateHandle} cua
 * {@code previousBackStackEntry}.
 */
public final class CalendarRecurrenceFragment extends BaseScreenFragment {

    /** Key luu lua chon khi view bi tao lai (xoay man hinh, doi theme). */
    private static final String STATE_MODE = "recurrenceMode";
    private static final String STATE_WEEKDAYS = "recurrenceWeekdays";

    private S06CalendarRecurrenceFragmentBinding binding;

    /** Thu dang chon, 1 = thu 2 ... 7 = chu nhat. */
    private final Set<Integer> selectedWeekdays = new LinkedHashSet<>();

    private CalendarEvent.Recurrence mode = CalendarEvent.Recurrence.NONE;

    @Nullable
    private CalendarWeekdayMonthAdapter monthAdapter;

    @Nullable
    private SavedStateHandle handle;

    public CalendarRecurrenceFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarRecurrenceFragmentBinding.bind(view);

        NavController navController = NavHostFragment.findNavController(this);
        handle = CalendarHandles.find(navController, R.id.cl_calendar_recurrence_root);

        readArguments();
        restoreState();
        setupTabs();
        setupChips();
        setupMonthCalendar();

        binding.btnBack.setOnClickListener(v -> navController.popBackStack());
        binding.btnCalendarSaveRecurrence.setOnClickListener(v -> deliverResult());

        hideStaticTimePicker();

        render();
    }

    @Override
    public void onDestroyView() {
        saveState();
        monthAdapter = null;
        binding = null;
        super.onDestroyView();
    }

    // ------------------------------------------------------------------ state

    private void readArguments() {
        Bundle args = getArguments();
        if (args == null) {
            return;
        }

        String modeName = args.getString(CalendarNavArgs.ARG_RECURRENCE);
        if (modeName != null) {
            try {
                mode = CalendarEvent.Recurrence.valueOf(modeName);
            } catch (IllegalArgumentException e) {
                mode = CalendarEvent.Recurrence.NONE;
            }
        }

        int[] weekdays = args.getIntArray(CalendarNavArgs.ARG_WEEKDAYS);
        if (weekdays != null) {
            for (int day : weekdays) {
                if (day >= 1 && day <= 7) {
                    selectedWeekdays.add(day);
                }
            }
        }

        // Kieu "tuy chon" ma chua co thu nao: mac dinh chon thu cua hom nay de
        // nut luu khong bao loi ngay khi vua mo man hinh.
        if (mode == CalendarEvent.Recurrence.CUSTOM && selectedWeekdays.isEmpty()) {
            selectedWeekdays.add(LocalDate.now().getDayOfWeek().getValue());
        }
    }

    /**
     * Doc lua chon dang do khi view bi tao lai.
     *
     * <p>Arguments chi phan anh trang thai luc **mo** man hinh; neu nguoi dung da
     * doi kieu lap roi xoay may, arguments van la gia tri cu.
     */
    private void restoreState() {
        if (handle == null) {
            return;
        }

        String savedMode = handle.get(STATE_MODE);
        if (savedMode != null) {
            try {
                mode = CalendarEvent.Recurrence.valueOf(savedMode);
            } catch (IllegalArgumentException e) {
                mode = CalendarEvent.Recurrence.NONE;
            }
        }

        int[] savedWeekdays = handle.get(STATE_WEEKDAYS);
        if (savedWeekdays != null) {
            selectedWeekdays.clear();
            for (int day : savedWeekdays) {
                if (day >= 1 && day <= 7) {
                    selectedWeekdays.add(day);
                }
            }
        }
    }

    private void saveState() {
        if (handle == null) {
            return;
        }

        int[] weekdays = new int[selectedWeekdays.size()];
        int index = 0;
        for (Integer day : selectedWeekdays) {
            weekdays[index++] = day;
        }

        handle.set(STATE_MODE, mode.name());
        handle.set(STATE_WEEKDAYS, weekdays);
    }

    /**
     * An khu "dieu chinh thoi gian" tinh co san trong layout.
     *
     * <p>Phan nay la di san tu mot man hinh Figma khac: ba cot so "00 00 00"
     * khong bam duoc, khong hien thi gio that cua su kien. De lai se khien nguoi
     * dung tuong minh dang chinh gio nhung khong co tac dung gi.
     */
    private void hideStaticTimePicker() {
        int gone = View.GONE;
        binding.tvCalendarAdjustTimeTitle.setVisibility(gone);
        binding.tvCalendarAdjustTimeSubtitle.setVisibility(gone);
        binding.clCalendarTimePickerCard.getRoot().setVisibility(gone);
    }

    private void setupTabs() {
        binding.btnCalendarTabDaily.setOnClickListener(v ->
                selectMode(CalendarEvent.Recurrence.DAILY));
        binding.btnCalendarTabWeekly.setOnClickListener(v ->
                selectMode(CalendarEvent.Recurrence.WEEKLY));
        binding.btnCalendarTabCustom.setOnClickListener(v ->
                selectMode(CalendarEvent.Recurrence.CUSTOM));
    }

    private void setupChips() {
        binding.btnCalendarChipMon.setOnClickListener(v -> toggleWeekday(DayOfWeek.MONDAY));
        binding.btnCalendarChipTue.setOnClickListener(v -> toggleWeekday(DayOfWeek.TUESDAY));
        binding.btnCalendarChipWed.setOnClickListener(v -> toggleWeekday(DayOfWeek.WEDNESDAY));
        binding.btnCalendarChipThu.setOnClickListener(v -> toggleWeekday(DayOfWeek.THURSDAY));
        binding.btnCalendarChipFri.setOnClickListener(v -> toggleWeekday(DayOfWeek.FRIDAY));
        binding.btnCalendarChipSat.setOnClickListener(v -> toggleWeekday(DayOfWeek.SATURDAY));
        binding.btnCalendarChipSun.setOnClickListener(v -> toggleWeekday(DayOfWeek.SUNDAY));
    }

    /**
     * Luoi ngay cua thang hien tai: bam vao mot ngay cung la bat/tat thu cua no.
     */
    private void setupMonthCalendar() {
        YearMonth month = YearMonth.now();

        binding.tvCalendarMonthTitle.setText(getString(
                R.string.tv_calendar_month_title_format,
                month.getMonthValue(),
                month.getYear()));

        monthAdapter = new CalendarWeekdayMonthAdapter(month, selectedWeekdays);
        monthAdapter.setListener(this::toggleWeekdayValue);

        binding.rvCalendarRecurrenceDays.rvCalendarDays.setLayoutManager(
                new GridLayoutManager(requireContext(), 7));
        binding.rvCalendarRecurrenceDays.rvCalendarDays.setAdapter(monthAdapter);
    }

    private void selectMode(@NonNull CalendarEvent.Recurrence newMode) {
        mode = newMode;

        // Chon "hang tuan" ma chua co thu: lay thu cua hom nay, giong cach cac
        // app lich mac dinh hoa lua chon.
        if (newMode == CalendarEvent.Recurrence.WEEKLY && selectedWeekdays.isEmpty()) {
            selectedWeekdays.add(LocalDate.now().getDayOfWeek().getValue());
        }

        render();
    }

    private void toggleWeekday(@NonNull DayOfWeek weekday) {
        toggleWeekdayValue(weekday.getValue());
    }

    /**
     * Bat/tat mot thu.
     *
     * <p>Bam chip khi dang o kieu khac se chuyen sang "tuy chon" luon, vi nguoi
     * dung ro rang dang muon chon thu cu the.
     */
    private void toggleWeekdayValue(int weekdayValue) {
        if (weekdayValue < 1 || weekdayValue > 7) {
            return;
        }

        if (mode != CalendarEvent.Recurrence.CUSTOM) {
            mode = CalendarEvent.Recurrence.CUSTOM;
        }

        if (!selectedWeekdays.remove(weekdayValue)) {
            selectedWeekdays.add(weekdayValue);
        }

        render();
    }

    // ----------------------------------------------------------------- render

    private void render() {
        if (binding == null) {
            return;
        }

        styleTab(binding.btnCalendarTabDaily, mode == CalendarEvent.Recurrence.DAILY);
        styleTab(binding.btnCalendarTabWeekly, mode == CalendarEvent.Recurrence.WEEKLY);
        styleTab(binding.btnCalendarTabCustom, mode == CalendarEvent.Recurrence.CUSTOM);

        boolean chipsEnabled = mode == CalendarEvent.Recurrence.CUSTOM;

        styleChip(binding.btnCalendarChipMon, selectedWeekdays.contains(1), chipsEnabled);
        styleChip(binding.btnCalendarChipTue, selectedWeekdays.contains(2), chipsEnabled);
        styleChip(binding.btnCalendarChipWed, selectedWeekdays.contains(3), chipsEnabled);
        styleChip(binding.btnCalendarChipThu, selectedWeekdays.contains(4), chipsEnabled);
        styleChip(binding.btnCalendarChipFri, selectedWeekdays.contains(5), chipsEnabled);
        styleChip(binding.btnCalendarChipSat, selectedWeekdays.contains(6), chipsEnabled);
        styleChip(binding.btnCalendarChipSun, selectedWeekdays.contains(7), chipsEnabled);

        // Khu vuc chon thu chi co nghia voi kieu "tuy chon".
        binding.llCalendarWeekdayCard.setAlpha(chipsEnabled ? 1f : 0.45f);

        if (monthAdapter != null) {
            monthAdapter.setHighlightEnabled(chipsEnabled);
            monthAdapter.refreshSelection();
        }
    }

    private void styleTab(@NonNull TextView tab, boolean active) {
        tab.setBackgroundResource(active
                ? R.drawable.bg_rectangle_13radius_blue_light
                : R.drawable.bg_rectangle_13radius_white);
        tab.setTextColor(active
                ? ContextCompat.getColor(requireContext(), R.color.study_blue)
                : 0xff5f6b84);
        tab.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void styleChip(@NonNull TextView chip, boolean selected, boolean enabled) {
        chip.setBackgroundResource(selected
                ? R.drawable.bg_rectangle_13radius_blue_light
                : R.drawable.bg_rectangle_13radius_app_bg_light);
        chip.setTextColor(selected
                ? ContextCompat.getColor(requireContext(), R.color.study_blue)
                : 0xff5f6b84);
        chip.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
        chip.setClickable(true);
        chip.setEnabled(true);
        chip.setAlpha(enabled ? 1f : 0.6f);
    }

    // ---------------------------------------------------------------- result

    private void deliverResult() {
        if (mode == CalendarEvent.Recurrence.CUSTOM && selectedWeekdays.isEmpty()) {
            Toast.makeText(requireContext(),
                    R.string.msg_calendar_recurrence_no_day, Toast.LENGTH_SHORT).show();
            return;
        }

        NavController navController = NavHostFragment.findNavController(this);
        NavBackStackEntry previous = navController.getPreviousBackStackEntry();

        if (previous != null) {
            List<Integer> ordered = new ArrayList<>(selectedWeekdays);
            Collections.sort(ordered);

            int[] weekdays = new int[ordered.size()];
            for (int i = 0; i < ordered.size(); i++) {
                weekdays[i] = ordered.get(i);
            }

            previous.getSavedStateHandle().set(CalendarNavArgs.RESULT_RECURRENCE, mode.name());
            previous.getSavedStateHandle().set(CalendarNavArgs.RESULT_WEEKDAYS, weekdays);
        }

        navController.popBackStack();
    }
}