package com.doan.studyy.features.calendar.ui;

import android.app.DatePickerDialog;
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
import com.doan.studyy.features.calendar.data.CalendarRecurrence;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

/**
 * Man hinh chon kieu lap (module 6).
 *
 * <p>Ba tab:
 * <ul>
 *   <li>Hang ngay: lap moi ngay tu ngay bat dau den ngay ket thuc (hoac khong ket thuc).</li>
 *   <li>Hang tuan: chon cac thu trong tuan, kem ngay bat dau / ket thuc.</li>
 *   <li>Tuy chon: bam tung ngay cu the tren lich thang.</li>
 * </ul>
 *
 * <p>Ngay bat dau cua hang ngay / hang tuan duoc phep o qua khu. Ngay da qua
 * chi bi chan o kieu "tuy chon" (lich thang).
 *
 * <p>Su kien cu lap theo thu o kieu {@code CUSTOM} ({@code weekdays}) van duoc
 * giu nguyen neu nguoi dung khong chon ngay cu the nao.
 *
 * <p>Ket qua tra ve man hinh truoc qua {@code savedStateHandle} cua
 * {@code previousBackStackEntry}.
 */
public final class CalendarRecurrenceFragment extends BaseScreenFragment {

    /** Key luu lua chon khi view bi tao lai (xoay man hinh, doi theme). */
    private static final String STATE_MODE = "recurrenceMode";
    private static final String STATE_DATES = "recurrenceDates";
    private static final String STATE_WEEKDAYS = "recurrenceWeekdays";
    private static final String STATE_LEGACY = "recurrenceLegacyWeekdays";
    private static final String STATE_START = "recurrenceStart";
    private static final String STATE_END = "recurrenceEnd";

    private S06CalendarRecurrenceFragmentBinding binding;

    /** Cac ngay cu the dang chon (kieu tuy chon). */
    private final Set<LocalDate> selectedDates = new TreeSet<>();

    /** Cac thu dang chon (kieu hang tuan), 1 = thu 2 ... 7 = chu nhat. */
    private final Set<Integer> selectedWeekdays = new TreeSet<>();

    /** Thu cu cua su kien lap theo thu kieu CUSTOM; giu nguyen neu khong chon ngay moi. */
    private int[] legacyWeekdays = new int[0];

    private CalendarEvent.Recurrence mode = CalendarEvent.Recurrence.NONE;

    /** Ngay bat dau chuoi lap (hang ngay / hang tuan); duoc phep o qua khu. */
    private LocalDate startDate = LocalDate.now();

    /** Ngay ket thuc chuoi lap; null = khong ket thuc. */
    @Nullable
    private LocalDate endDate;

    private YearMonth month = YearMonth.now();

    private boolean rendering;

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
        setupWeekdayChips();
        setupRange();
        setupMonthCalendar();

        binding.btnBack.setOnClickListener(v -> navController.popBackStack());
        binding.btnCalendarSaveRecurrence.setOnClickListener(v -> deliverResult());

        hideStaticViews();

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

        long startEpoch = args.getLong(CalendarNavArgs.ARG_START_EPOCH, CalendarNavArgs.NO_DATE);
        if (startEpoch != CalendarNavArgs.NO_DATE) {
            startDate = LocalDate.ofEpochDay(startEpoch);
        }

        long endEpoch = args.getLong(CalendarNavArgs.ARG_END_EPOCH, CalendarNavArgs.NO_DATE);
        endDate = endEpoch == CalendarNavArgs.NO_DATE ? null : LocalDate.ofEpochDay(endEpoch);

        long[] dates = args.getLongArray(CalendarNavArgs.ARG_CUSTOM_DATES);
        if (dates != null) {
            for (long epoch : dates) {
                selectedDates.add(LocalDate.ofEpochDay(epoch));
            }
        }

        int[] weekdays = args.getIntArray(CalendarNavArgs.ARG_WEEKDAYS);
        if (weekdays != null) {
            if (mode == CalendarEvent.Recurrence.WEEKLY) {
                for (int weekday : weekdays) {
                    addWeekday(weekday);
                }
            } else if (mode == CalendarEvent.Recurrence.CUSTOM && selectedDates.isEmpty()) {
                legacyWeekdays = weekdays.clone();
            }
        }

        seedSelection();

        if (mode == CalendarEvent.Recurrence.CUSTOM && !selectedDates.isEmpty()) {
            month = YearMonth.from(((TreeSet<LocalDate>) selectedDates).first());
        } else {
            month = YearMonth.from(startDate);
        }
    }

    /**
     * Gia tri dau khi mot kieu lap duoc chon ma chua co lua chon nao: hang tuan
     * lay thu cua ngay bat dau; tuy chon lay ngay bat dau (hoac hom nay neu ngay
     * bat dau da qua, vi lich thang khong cho bam ngay da qua nen se khong bo
     * chon duoc).
     */
    private void seedSelection() {
        if (mode == CalendarEvent.Recurrence.WEEKLY && selectedWeekdays.isEmpty()) {
            selectedWeekdays.add(CalendarRecurrence.weekdayValue(startDate));
        }
        if (mode == CalendarEvent.Recurrence.CUSTOM
                && selectedDates.isEmpty() && legacyWeekdays.length == 0) {
            LocalDate today = LocalDate.now();
            selectedDates.add(startDate.isBefore(today) ? today : startDate);
        }
    }

    private void addWeekday(int weekday) {
        if (weekday >= 1 && weekday <= 7) {
            selectedWeekdays.add(weekday);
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
        if (savedMode == null) {
            return;
        }

        try {
            mode = CalendarEvent.Recurrence.valueOf(savedMode);
        } catch (IllegalArgumentException e) {
            mode = CalendarEvent.Recurrence.NONE;
        }

        long[] savedDates = handle.get(STATE_DATES);
        if (savedDates != null) {
            selectedDates.clear();
            for (long epoch : savedDates) {
                selectedDates.add(LocalDate.ofEpochDay(epoch));
            }
        }

        int[] savedWeekdays = handle.get(STATE_WEEKDAYS);
        if (savedWeekdays != null) {
            selectedWeekdays.clear();
            for (int weekday : savedWeekdays) {
                addWeekday(weekday);
            }
        }

        int[] savedLegacy = handle.get(STATE_LEGACY);
        if (savedLegacy != null) {
            legacyWeekdays = savedLegacy;
        }

        Long savedStart = handle.get(STATE_START);
        if (savedStart != null && savedStart != CalendarNavArgs.NO_DATE) {
            startDate = LocalDate.ofEpochDay(savedStart);
        }

        Long savedEnd = handle.get(STATE_END);
        if (savedEnd != null) {
            endDate = savedEnd == CalendarNavArgs.NO_DATE ? null : LocalDate.ofEpochDay(savedEnd);
        }
    }

    private void saveState() {
        if (handle == null) {
            return;
        }

        handle.set(STATE_MODE, mode.name());
        handle.set(STATE_DATES, toEpochArray());
        handle.set(STATE_WEEKDAYS, toWeekdayArray());
        handle.set(STATE_LEGACY, legacyWeekdays);
        handle.set(STATE_START, startDate.toEpochDay());
        handle.set(STATE_END, endDate == null ? CalendarNavArgs.NO_DATE : endDate.toEpochDay());
    }

    @NonNull
    private long[] toEpochArray() {
        long[] result = new long[selectedDates.size()];
        int index = 0;
        for (LocalDate date : selectedDates) {
            result[index++] = date.toEpochDay();
        }
        return result;
    }

    @NonNull
    private int[] toWeekdayArray() {
        int[] result = new int[selectedWeekdays.size()];
        int index = 0;
        for (int weekday : selectedWeekdays) {
            result[index++] = weekday;
        }
        return result;
    }

    /**
     * An khu "dieu chinh thoi gian" con sot lai tu layout Figma; no khong con
     * tac dung o man hinh nay.
     */
    private void hideStaticViews() {
        int gone = View.GONE;
        binding.tvCalendarAdjustTimeTitle.setVisibility(gone);
        binding.tvCalendarAdjustTimeSubtitle.setVisibility(gone);
        binding.clCalendarTimePickerCard.getRoot().setVisibility(gone);
    }

    // ------------------------------------------------------------------ setup

    private void setupTabs() {
        binding.btnCalendarTabDaily.setOnClickListener(v ->
                selectMode(CalendarEvent.Recurrence.DAILY));
        binding.btnCalendarTabWeekly.setOnClickListener(v ->
                selectMode(CalendarEvent.Recurrence.WEEKLY));
        binding.btnCalendarTabCustom.setOnClickListener(v ->
                selectMode(CalendarEvent.Recurrence.CUSTOM));
    }

    @NonNull
    private TextView[] weekdayChips() {
        return new TextView[]{
                binding.btnCalendarChipMon,
                binding.btnCalendarChipTue,
                binding.btnCalendarChipWed,
                binding.btnCalendarChipThu,
                binding.btnCalendarChipFri,
                binding.btnCalendarChipSat,
                binding.btnCalendarChipSun,
        };
    }

    private void setupWeekdayChips() {
        TextView[] chips = weekdayChips();
        for (int i = 0; i < chips.length; i++) {
            int weekday = i + 1;
            chips[i].setClickable(true);
            chips[i].setFocusable(true);
            chips[i].setOnClickListener(v -> toggleWeekday(weekday));
        }
    }

    private void setupRange() {
        binding.tvCalendarRepeatStart.setOnClickListener(v ->
                pickDate(startDate, picked -> {
                    startDate = picked;
                    // Ngay bat dau doi sang sau ngay ket thuc: keo ngay ket thuc
                    // theo de khong phai sua hai lan.
                    if (endDate != null && endDate.isBefore(picked)) {
                        endDate = picked;
                    }
                    render();
                }));

        binding.tvCalendarRepeatEnd.setOnClickListener(v -> {
            if (endDate == null) {
                endDate = startDate.plusMonths(1);
                render();
            }
            pickDate(endDate, picked -> {
                if (picked.isBefore(startDate)) {
                    Toast.makeText(requireContext(),
                            R.string.msg_calendar_recurrence_end_before_start,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                endDate = picked;
                render();
            });
        });

        binding.swCalendarRepeatForever.setOnCheckedChangeListener((button, forever) -> {
            if (rendering) {
                return;
            }
            endDate = forever ? null : startDate.plusMonths(1);
            render();
        });
    }

    /** Hop chon ngay; khong chan ngay trong qua khu. */
    private void pickDate(@NonNull LocalDate initial, @NonNull Consumer<LocalDate> onPicked) {
        new DatePickerDialog(
                requireContext(),
                (picker, year, monthOfYear, dayOfMonth) -> {
                    if (binding == null) {
                        return;
                    }
                    onPicked.accept(LocalDate.of(year, monthOfYear + 1, dayOfMonth));
                },
                initial.getYear(),
                initial.getMonthValue() - 1,
                initial.getDayOfMonth()
        ).show();
    }

    /** Luoi ngay cua thang dang xem; bam vao mot ngay la chon / bo chon ngay do. */
    private void setupMonthCalendar() {
        monthAdapter = new CalendarWeekdayMonthAdapter(month, selectedDates);
        monthAdapter.setListener(this::toggleDate);

        binding.rvCalendarRecurrenceDays.rvCalendarDays.setLayoutManager(
                new GridLayoutManager(requireContext(), 7));
        binding.rvCalendarRecurrenceDays.rvCalendarDays.setAdapter(monthAdapter);

        binding.btnCalendarPrevMonth.setOnClickListener(v -> changeMonth(-1));
        binding.btnCalendarNextMonth.setOnClickListener(v -> changeMonth(1));

        renderMonthTitle();
    }

    private void changeMonth(int delta) {
        month = month.plusMonths(delta);
        renderMonthTitle();
        if (monthAdapter != null) {
            monthAdapter.rebuild(month);
        }
    }

    private void renderMonthTitle() {
        binding.tvCalendarMonthTitle.setText(getString(
                R.string.tv_calendar_month_title_format,
                month.getMonthValue(),
                month.getYear()));
    }

    // ---------------------------------------------------------------- actions

    private void selectMode(@NonNull CalendarEvent.Recurrence newMode) {
        mode = newMode;
        seedSelection();
        render();
    }

    private void toggleWeekday(int weekday) {
        if (!selectedWeekdays.remove(weekday)) {
            selectedWeekdays.add(weekday);
        }
        render();
    }

    /**
     * Bat/tat mot ngay.
     *
     * <p>Bam ngay khi dang o kieu khac se chuyen sang "tuy chon" luon, vi nguoi
     * dung ro rang dang muon chon ngay cu the.
     */
    private void toggleDate(@NonNull LocalDate date) {
        if (mode != CalendarEvent.Recurrence.CUSTOM) {
            mode = CalendarEvent.Recurrence.CUSTOM;
        }

        // Da chon ngay cu the thi khong con giu lich cu theo thu.
        legacyWeekdays = new int[0];

        if (!selectedDates.remove(date)) {
            selectedDates.add(date);
        }

        render();
    }

    // ----------------------------------------------------------------- render

    private void render() {
        if (binding == null) {
            return;
        }

        boolean daily = mode == CalendarEvent.Recurrence.DAILY;
        boolean weekly = mode == CalendarEvent.Recurrence.WEEKLY;
        boolean custom = mode == CalendarEvent.Recurrence.CUSTOM;

        styleTab(binding.btnCalendarTabDaily, daily);
        styleTab(binding.btnCalendarTabWeekly, weekly);
        styleTab(binding.btnCalendarTabCustom, custom);

        binding.tvCalendarSelectDaysLabel.setText(noticeText());

        binding.llCalendarWeekdayChips.setVisibility(weekly ? View.VISIBLE : View.GONE);
        TextView[] chips = weekdayChips();
        for (int i = 0; i < chips.length; i++) {
            styleChip(chips[i], selectedWeekdays.contains(i + 1));
        }

        binding.llCalendarRepeatRange.setVisibility(daily || weekly ? View.VISIBLE : View.GONE);
        binding.tvCalendarRepeatStart.setText(getString(
                R.string.tv_calendar_repeat_start_format,
                CalendarRecurrenceText.DATE_FORMAT.format(startDate)));
        binding.tvCalendarRepeatEnd.setText(getString(
                R.string.tv_calendar_repeat_end_format,
                endDate == null
                        ? getString(R.string.sw_calendar_repeat_forever)
                        : CalendarRecurrenceText.DATE_FORMAT.format(endDate)));
        binding.tvCalendarRepeatEnd.setAlpha(endDate == null ? 0.5f : 1f);

        rendering = true;
        binding.swCalendarRepeatForever.setChecked(endDate == null);
        rendering = false;

        if (monthAdapter != null) {
            monthAdapter.setHighlightEnabled(custom);
            monthAdapter.refreshSelection();
        }
    }

    @NonNull
    private String noticeText() {
        switch (mode) {
            case CUSTOM:
                if (selectedDates.isEmpty() && legacyWeekdays.length > 0) {
                    return getString(R.string.msg_calendar_recurrence_legacy);
                }
                return getString(R.string.msg_calendar_recurrence_dates_selected,
                        selectedDates.size());
            case DAILY:
                return getString(R.string.tv_calendar_repeat_daily_label);
            case WEEKLY:
                return getString(R.string.tv_calendar_repeat_weekly_label);
            case NONE:
            default:
                return getString(R.string.tv_calendar_select_days_label);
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

    private void styleChip(@NonNull TextView chip, boolean active) {
        chip.setBackgroundResource(active
                ? R.drawable.bg_rectangle_13radius_blue_light
                : R.drawable.bg_rectangle_13radius_app_bg_light);
        chip.setTextColor(active
                ? ContextCompat.getColor(requireContext(), R.color.study_blue)
                : 0xff5f6b84);
        chip.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
    }

    // ---------------------------------------------------------------- result

    private void deliverResult() {
        boolean daily = mode == CalendarEvent.Recurrence.DAILY;
        boolean weekly = mode == CalendarEvent.Recurrence.WEEKLY;
        boolean keepLegacy = mode == CalendarEvent.Recurrence.CUSTOM
                && selectedDates.isEmpty() && legacyWeekdays.length > 0;

        if (mode == CalendarEvent.Recurrence.CUSTOM && selectedDates.isEmpty() && !keepLegacy) {
            toast(R.string.msg_calendar_recurrence_no_day);
            return;
        }

        if (weekly && selectedWeekdays.isEmpty()) {
            toast(R.string.msg_calendar_recurrence_no_weekday);
            return;
        }

        if ((daily || weekly) && endDate != null) {
            if (endDate.isBefore(startDate)) {
                toast(R.string.msg_calendar_recurrence_end_before_start);
                return;
            }
            if (weekly && CalendarRecurrence.firstWeeklyDay(startDate, selectedWeekdays)
                    .isAfter(endDate)) {
                toast(R.string.msg_calendar_recurrence_no_occurrence);
                return;
            }
        }

        NavController navController = NavHostFragment.findNavController(this);
        NavBackStackEntry previous = navController.getPreviousBackStackEntry();

        if (previous != null) {
            boolean ranged = daily || weekly;
            long[] dates = mode == CalendarEvent.Recurrence.CUSTOM && !keepLegacy
                    ? toEpochArray()
                    : new long[0];
            int[] weekdays = weekly ? toWeekdayArray() : keepLegacy ? legacyWeekdays : new int[0];

            SavedStateHandle result = previous.getSavedStateHandle();
            result.set(CalendarNavArgs.RESULT_RECURRENCE, mode.name());
            result.set(CalendarNavArgs.RESULT_WEEKDAYS, weekdays);
            result.set(CalendarNavArgs.RESULT_CUSTOM_DATES, dates);
            result.set(CalendarNavArgs.RESULT_REPEAT_START,
                    ranged ? startDate.toEpochDay() : CalendarNavArgs.NO_DATE);
            result.set(CalendarNavArgs.RESULT_REPEAT_END,
                    ranged && endDate != null ? endDate.toEpochDay() : CalendarNavArgs.NO_DATE);
        }

        navController.popBackStack();
    }

    private void toast(int message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}
