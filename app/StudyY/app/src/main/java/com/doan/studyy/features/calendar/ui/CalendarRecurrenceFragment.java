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
 * Màn hình chọn kiểu lặp (module 6).
 *
 * <p>Ba tab:
 * <ul>
 *   <li>Hàng ngày: lặp mỗi ngày từ ngày bắt đầu đến ngày kết thúc (hoặc không kết thúc).</li>
 *   <li>Hàng tuần: chọn các thứ trong tuần, kèm ngày bắt đầu / kết thúc.</li>
 *   <li>Tùy chọn: bấm từng ngày cụ thể trên lịch tháng.</li>
 * </ul>
 *
 * <p>Ngày bắt đầu của hàng ngày / hàng tuần được phép ở quá khứ. Ngày đã qua
 * chỉ bị chặn ở kiểu "tùy chọn" (lịch tháng).
 *
 * <p>Sự kiện cũ lặp theo thứ ở kiểu {@code CUSTOM} ({@code weekdays}) vẫn được
 * giữ nguyên nếu người dùng không chọn ngày cụ thể nào.
 *
 * <p>Kết quả trả về màn hình trước qua {@code savedStateHandle} của
 * {@code previousBackStackEntry}.
 */
public final class CalendarRecurrenceFragment extends BaseScreenFragment {

    /** Key lưu lựa chọn khi view bị tạo lại (xoay màn hình, đổi theme). */
    private static final String STATE_MODE = "recurrenceMode";
    private static final String STATE_DATES = "recurrenceDates";
    private static final String STATE_WEEKDAYS = "recurrenceWeekdays";
    private static final String STATE_LEGACY = "recurrenceLegacyWeekdays";
    private static final String STATE_START = "recurrenceStart";
    private static final String STATE_END = "recurrenceEnd";

    private S06CalendarRecurrenceFragmentBinding binding;

    /** Các ngày cụ thể đang chọn (kiểu tùy chọn). */
    private final Set<LocalDate> selectedDates = new TreeSet<>();

    /** Các thứ đang chọn (kiểu hàng tuần), 1 = thứ 2 ... 7 = chủ nhật. */
    private final Set<Integer> selectedWeekdays = new TreeSet<>();

    /** Thứ cũ của sự kiện lặp theo thứ kiểu CUSTOM; giữ nguyên nếu không chọn ngày mới. */
    private int[] legacyWeekdays = new int[0];

    private CalendarEvent.Recurrence mode = CalendarEvent.Recurrence.NONE;

    /** Ngày bắt đầu chuỗi lặp (hàng ngày / hàng tuần); được phép ở quá khứ. */
    private LocalDate startDate = LocalDate.now();

    /** Ngày kết thúc chuỗi lặp; null = không kết thúc. */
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
     * Giá trị đầu khi một kiểu lặp được chọn mà chưa có lựa chọn nào: hàng tuần
     * lấy thứ của ngày bắt đầu; tùy chọn lấy ngày bắt đầu (hoặc hôm nay nếu ngày
     * bắt đầu đã qua, vì lịch tháng không cho bấm ngày đã qua nên sẽ không bỏ
     * chọn được).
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
     * Đọc lựa chọn dang dở khi view bị tạo lại.
     *
     * <p>Arguments chỉ phản ánh trạng thái lúc **mở** màn hình; nếu người dùng đã
     * đổi kiểu lặp rồi xoay máy, arguments vẫn là giá trị cũ.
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
     * Ẩn khu "điều chỉnh thời gian" còn sót lại từ layout Figma; nó không còn
     * tác dụng ở màn hình này.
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
                    // Ngày bắt đầu đổi sang sau ngày kết thúc: kéo ngày kết thúc
                    // theo để không phải sửa hai lần.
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

    /** Hộp chọn ngày; không chặn ngày trong quá khứ. */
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

    /** Lưới ngày của tháng đang xem; bấm vào một ngày là chọn / bỏ chọn ngày đó. */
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
     * Bật/tắt một ngày.
     *
     * <p>Bấm ngày khi đang ở kiểu khác sẽ chuyển sang "tùy chọn" luôn, vì người
     * dùng rõ ràng đang muốn chọn ngày cụ thể.
     */
    private void toggleDate(@NonNull LocalDate date) {
        if (mode != CalendarEvent.Recurrence.CUSTOM) {
            mode = CalendarEvent.Recurrence.CUSTOM;
        }

        // Đã chọn ngày cụ thể thì không còn giữ lịch cũ theo thứ.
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
