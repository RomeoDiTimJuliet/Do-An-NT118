package com.doan.studyy.features.calendar.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S06CalendarCreateEventFragmentBinding;
import com.doan.studyy.features.calendar.data.CalendarEvent;
import com.doan.studyy.features.calendar.data.CalendarRecurrence;
import com.doan.studyy.features.calendar.data.CalendarRepository;
import com.doan.studyy.features.calendar.data.CalendarEventDefaults;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Màn hình tạo sự kiện (module 6).
 *
 * <p>Trạng thái nhập được giữ trong {@link SavedStateHandle} của chính màn hình
 * này (không phải biến instance): khi mở màn chọn giờ / lặp lại, Fragment bị hủy
 * và tạo lại khi quay về, nên dữ liệu phải nằm ở chỗ sống lâu hơn view.
 */
public final class CalendarCreateEventFragment extends BaseScreenFragment {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());

    /** Giờ mặc định: giờ kế tiếp kể từ lúc mở màn hình, kéo dài một giờ. */
    private S06CalendarCreateEventFragmentBinding binding;
    private CalendarRepository repository;
    private SavedStateHandle handle;

    /** Ngày của sự kiện, lấy từ màn lịch. */
    private LocalDate day = LocalDate.now();

    public CalendarCreateEventFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarCreateEventFragmentBinding.bind(view);
        repository = CalendarRepository.get(requireContext());

        NavController navController = NavHostFragment.findNavController(this);
        handle = CalendarHandles.findOr(
                navController,
                R.id.cl_calendar_create_event_root,
                new SavedStateHandle()
        );

        readArguments();
        initializeDraft();
        applyPickerResults();

        restoreTextFields();
        renderTimes();
        renderRecurrence();
        renderReminder();

        // Màn hình bị hủy view khi mở màn chọn giờ / lặp lại, nên chữ đã nhập
        // phải được cất vào savedState trước khi rời đi — nếu không người dùng
        // quay về sẽ thấy form trống.
        binding.etCalendarEventName.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                saveTextFields();
            }
        });
        binding.etCalendarEventNote.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                saveTextFields();
            }
        });

        binding.tvCalendarStartTime.setOnClickListener(v ->
                showTimeDialog(CalendarNavArgs.TIME_TARGET_START));
        binding.btnCalendarStartTime.setOnClickListener(v ->
                showTimeDialog(CalendarNavArgs.TIME_TARGET_START));

        binding.tvCalendarEndTime.setOnClickListener(v ->
                showTimeDialog(CalendarNavArgs.TIME_TARGET_END));
        binding.btnCalendarEndTime.setOnClickListener(v ->
                showTimeDialog(CalendarNavArgs.TIME_TARGET_END));

        binding.btnCalendarRecurrence.setOnClickListener(v -> {
            saveTextFields();
            openRecurrence(navController);
        });
        binding.flCalendarReminderCard.setOnClickListener(v ->
                CalendarReminderDialog.show(requireContext(), currentReminder(), minutes -> {
                    handle.set(DRAFT_REMINDER, minutes == null ? NO_REMINDER : minutes);
                    renderReminder();
                }));
        binding.btnBack.setOnClickListener(v -> navController.popBackStack());
        binding.btnCalendarSave.setOnClickListener(v -> saveEvent(navController));
    }

    @Override
    public void onDestroyView() {
        // Lưu lại chữ đã nhập trước khi view bị hủy (mở màn chọn giờ/lặp lại,
        // hoặc rời màn hình bằng phím Back).
        saveTextFields();
        super.onDestroyView();
        binding = null;
    }

    // ------------------------------------------------------------------ state

    private void readArguments() {
        Bundle args = getArguments();
        long epochDay = args == null ? -1L : args.getLong(CalendarNavArgs.ARG_DAY_EPOCH, -1L);
        day = epochDay < 0 ? LocalDate.now() : LocalDate.ofEpochDay(epochDay);
    }

    /** Đặt giá trị mặc định cho lần mở đầu tiên. */
    private void initializeDraft() {
        if (handle.get(DRAFT_START) == null) {
            int start = CalendarEventDefaults.startMinutes(LocalTime.now());
            handle.set(DRAFT_START, start);
            handle.set(DRAFT_END, CalendarEventDefaults.endMinutes(start));
        }
        if (handle.get(DRAFT_END) == null) {
            int start = startMinutes();
            handle.set(DRAFT_END, CalendarEventDefaults.endMinutes(start));
        }
        if (handle.get(DRAFT_RECURRENCE) == null) {
            handle.set(DRAFT_RECURRENCE, CalendarEvent.Recurrence.NONE.name());
        }
        if (handle.get(DRAFT_WEEKDAYS) == null) {
            handle.set(DRAFT_WEEKDAYS, new int[0]);
        }
        if (handle.get(DRAFT_CUSTOM_DATES) == null) {
            handle.set(DRAFT_CUSTOM_DATES, new long[0]);
        }
    }

    /**
     * Đọc kết quả từ màn lặp lại.
     *
     * <p>Màn hình này bị tạo lại khi quay về nên chỉ cần đọc một lần trong
     * {@code onViewCreated}, rồi xóa key để lần sau không áp dụng lại giá trị cũ.
     */
    private void applyPickerResults() {
        String recurrence = handle.get(CalendarNavArgs.RESULT_RECURRENCE);
        if (recurrence != null) {
            handle.set(DRAFT_RECURRENCE, recurrence);
        }

        int[] weekdays = handle.get(CalendarNavArgs.RESULT_WEEKDAYS);
        if (weekdays != null) {
            handle.set(DRAFT_WEEKDAYS, weekdays);
        }

        long[] customDates = handle.get(CalendarNavArgs.RESULT_CUSTOM_DATES);
        if (customDates != null) {
            handle.set(DRAFT_CUSTOM_DATES, customDates);
        }

        Long repeatStart = handle.get(CalendarNavArgs.RESULT_REPEAT_START);
        if (repeatStart != null) {
            handle.set(DRAFT_REPEAT_START, repeatStart);
        }

        Long repeatEnd = handle.get(CalendarNavArgs.RESULT_REPEAT_END);
        if (repeatEnd != null) {
            handle.set(DRAFT_REPEAT_END, repeatEnd);
        }

        // Đã áp dụng xong: xóa để không áp dụng lại khi màn hình được tạo lại vì
        // lý do khác (xoay màn hình, đổi theme...).
        handle.remove(CalendarNavArgs.RESULT_RECURRENCE);
        handle.remove(CalendarNavArgs.RESULT_WEEKDAYS);
        handle.remove(CalendarNavArgs.RESULT_CUSTOM_DATES);
        handle.remove(CalendarNavArgs.RESULT_REPEAT_START);
        handle.remove(CalendarNavArgs.RESULT_REPEAT_END);
    }

    // ----------------------------------------------------------------- render

    /** Điền lại tên / ghi chú đã nhập khi view được tạo lại. */
    private void restoreTextFields() {
        if (binding == null) {
            return;
        }

        String title = handle.get(DRAFT_TITLE);
        if (title != null && binding.etCalendarEventName.getText().length() == 0) {
            binding.etCalendarEventName.setText(title);
        }

        String note = handle.get(DRAFT_NOTE);
        if (note != null && binding.etCalendarEventNote.getText().length() == 0) {
            binding.etCalendarEventNote.setText(note);
        }
    }

    /** Cất tên / ghi chú vào {@link SavedStateHandle} trước khi rời màn hình. */
    private void saveTextFields() {
        if (binding == null) {
            return;
        }

        handle.set(DRAFT_TITLE, textOf(binding.etCalendarEventName));
        handle.set(DRAFT_NOTE, textOf(binding.etCalendarEventNote));
    }

    @NonNull
    private static String textOf(@NonNull android.widget.EditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    private void renderTimes() {
        if (binding == null) {
            return;
        }
        binding.tvCalendarStartTime.setText(formatMinutes(startMinutes()));
        binding.tvCalendarEndTime.setText(formatMinutes(endMinutes()));
    }

    private void renderRecurrence() {
        if (binding == null) {
            return;
        }

        binding.tvCalendarRecurrenceValue.setText(CalendarRecurrenceText.describe(
                requireContext(),
                currentRecurrence(),
                currentWeekdays(),
                currentCustomDates().length,
                repeatEnd()));
    }

    // ---------------------------------------------------------------- actions

    /** Popup chọn giờ ngay trên màn hình này; không mở màn hình khác. */
    private void showTimeDialog(@NonNull String target) {
        boolean end = CalendarNavArgs.TIME_TARGET_END.equals(target);

        CalendarTimeDialog.show(
                requireContext(),
                end ? R.string.tv_calendar_pick_end_time_title
                        : R.string.tv_calendar_pick_start_time_title,
                end ? endMinutes() : startMinutes(),
                minutes -> {
                    if (binding == null) {
                        return;
                    }
                    if (end) {
                        handle.set(DRAFT_END, minutes);
                    } else {
                        handle.set(DRAFT_START, minutes);
                        // Giờ bắt đầu đổi sang sau giờ kết thúc: kéo giờ kết thúc
                        // theo để không phải sửa hai lần.
                        if (endMinutes() <= minutes) {
                            handle.set(DRAFT_END, Math.min(minutes + 60, 24 * 60 - 1));
                        }
                    }
                    renderTimes();
                }
        );
    }

    /**
     * Ngày bắt đầu chuỗi lặp hàng ngày / hàng tuần: ngày người dùng đã chọn ở
     * màn lặp lại, mặc định là ngày đang xem. Không bị đẩy sang hôm nay / ngày
     * mai, nên có thể đặt lịch cho ngày trong quá khứ.
     */
    @NonNull
    private LocalDate repeatStart() {
        Long value = handle.get(DRAFT_REPEAT_START);
        return value == null || value == CalendarNavArgs.NO_DATE
                ? day
                : LocalDate.ofEpochDay(value);
    }

    /** Ngày kết thúc chuỗi lặp; null = không kết thúc. */
    @Nullable
    private LocalDate repeatEnd() {
        Long value = handle.get(DRAFT_REPEAT_END);
        return value == null || value == CalendarNavArgs.NO_DATE
                ? null
                : LocalDate.ofEpochDay(value);
    }

    private void openRecurrence(@NonNull NavController navController) {
        saveTextFields();

        LocalDate end = repeatEnd();

        Bundle args = new Bundle();
        args.putString(CalendarNavArgs.ARG_RECURRENCE, currentRecurrence().name());
        args.putIntArray(CalendarNavArgs.ARG_WEEKDAYS, currentWeekdays());
        args.putLongArray(CalendarNavArgs.ARG_CUSTOM_DATES, currentCustomDates());
        args.putLong(CalendarNavArgs.ARG_START_EPOCH, repeatStart().toEpochDay());
        args.putLong(CalendarNavArgs.ARG_END_EPOCH,
                end == null ? CalendarNavArgs.NO_DATE : end.toEpochDay());

        NavRoutes.navigate(
                navController,
                R.id.cl_calendar_recurrence_root,
                null,
                args
        );
    }

    private void saveEvent(@NonNull NavController navController) {
        String title = binding.etCalendarEventName.getText() == null
                ? ""
                : binding.etCalendarEventName.getText().toString().trim();

        if (title.isEmpty()) {
            binding.etCalendarEventName.setError(getString(R.string.msg_calendar_title_required));
            binding.etCalendarEventName.requestFocus();
            return;
        }
        binding.etCalendarEventName.setError(null);

        int startMinutes = startMinutes();
        int endMinutes = endMinutes();

        if (endMinutes <= startMinutes) {
            Toast.makeText(requireContext(),
                    R.string.msg_calendar_time_invalid, Toast.LENGTH_SHORT).show();
            return;
        }

        String note = binding.etCalendarEventNote.getText() == null
                ? null
                : binding.etCalendarEventNote.getText().toString().trim();

        CalendarEvent.Recurrence recurrence = currentRecurrence();
        List<LocalDate> customDates = new ArrayList<>();
        if (recurrence == CalendarEvent.Recurrence.CUSTOM) {
            for (long epochDay : currentCustomDates()) {
                customDates.add(LocalDate.ofEpochDay(epochDay));
            }
        }

        List<Integer> weekdays = toIntegerList(currentWeekdays());
        LocalDate repeatEnd = null;

        // Sự kiện lặp: ngày bắt đầu là ngày đầu tiên trong danh sách (tùy chọn)
        // hoặc ngày do người dùng chọn (hàng ngày / hàng tuần). Hàng tuần phải
        // bắt đầu ở một ngày đúng thứ đã chọn.
        LocalDate startDay;
        if (!customDates.isEmpty()) {
            startDay = java.util.Collections.min(customDates);
        } else if (recurrence == CalendarEvent.Recurrence.DAILY) {
            startDay = repeatStart();
            repeatEnd = repeatEnd();
        } else if (recurrence == CalendarEvent.Recurrence.WEEKLY) {
            startDay = CalendarRecurrence.firstWeeklyDay(repeatStart(), weekdays);
            repeatEnd = repeatEnd();
        } else {
            startDay = day;
        }

        if (recurrence != CalendarEvent.Recurrence.WEEKLY) {
            weekdays = recurrence == CalendarEvent.Recurrence.CUSTOM
                    ? weekdays
                    : new ArrayList<>();
        }

        if (repeatEnd != null && repeatEnd.isBefore(startDay)) {
            Toast.makeText(requireContext(),
                    R.string.msg_calendar_recurrence_no_occurrence, Toast.LENGTH_SHORT).show();
            return;
        }

        CalendarEvent event = CalendarEvent.create(
                title,
                note == null || note.isEmpty() ? null : note,
                millisAt(startDay, startMinutes),
                millisAt(startDay, endMinutes)
        );
        event.setRecurrence(recurrence);
        event.setWeekdays(weekdays);
        event.setCustomDates(customDates);
        event.setRepeatUntil(repeatEnd);
        event.setColorKey(0);
        event.setReminderMinutes(currentReminder());

        repository.save(event);

        Toast.makeText(requireContext(),
                R.string.msg_calendar_event_saved, Toast.LENGTH_SHORT).show();

        goBackToCalendar(navController);
    }

    /**
     * Quay về màn lịch.
     *
     * <p>Ưu tiên {@code popBackStack()} vì màn lịch nằm ngay dưới trong back
     * stack và tự đọc lại dữ liệu trong {@code onResume()}. Chỉ khi không còn
     * màn lịch nào (ví dụ mở thẳng màn tạo bằng deep link) mới navigate kèm
     * {@code popUpTo} để không chồng thêm một bản sao.
     */
    private void goBackToCalendar(@NonNull NavController navController) {
        NavBackStackEntry events = navController.getPreviousBackStackEntry();
        if (events != null) {
            events.getSavedStateHandle().set(CalendarNavArgs.RESULT_RELOAD, true);
        }

        if (navController.popBackStack()) {
            return;
        }

        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.cl_calendar_events_root, false)
                .setLaunchSingleTop(true)
                .build();

        NavRoutes.navigate(navController, R.id.cl_calendar_events_root, options);
    }

    // ------------------------------------------------------------------ draft

    @Nullable
    private Integer currentReminder() {
        Integer value = handle.get(DRAFT_REMINDER);
        return value == null || value < 0 ? null : value;
    }

    private void renderReminder() {
        if (binding == null) {
            return;
        }
        binding.tvCalendarReminderValue.setText(
                CalendarReminderDialog.describe(requireContext(), currentReminder()));
    }

    private static final String DRAFT_REMINDER = "draftReminderMinutes";
    private static final int NO_REMINDER = -1;


    private int startMinutes() {
        Integer value = handle.get(DRAFT_START);
        return value == null ? CalendarEventDefaults.startMinutes(LocalTime.now()) : value;
    }

    private int endMinutes() {
        Integer value = handle.get(DRAFT_END);
        return value == null ? CalendarEventDefaults.endMinutes(startMinutes()) : value;
    }

    @NonNull
    private CalendarEvent.Recurrence currentRecurrence() {
        String name = handle.get(DRAFT_RECURRENCE);

        if (name == null) {
            return CalendarEvent.Recurrence.NONE;
        }

        try {
            return CalendarEvent.Recurrence.valueOf(name);
        } catch (IllegalArgumentException e) {
            // Giá trị lạ do phiên bản cũ / dữ liệu sửa tay: quay về mặc định thay
            // vì crash màn hình tạo sự kiện.
            return CalendarEvent.Recurrence.NONE;
        }
    }

    @NonNull
    private int[] currentWeekdays() {
        int[] weekdays = handle.get(DRAFT_WEEKDAYS);
        return weekdays == null ? new int[0] : weekdays;
    }

    @NonNull
    private long[] currentCustomDates() {
        long[] dates = handle.get(DRAFT_CUSTOM_DATES);
        return dates == null ? new long[0] : dates;
    }

    private static long millisAt(@NonNull LocalDate date, int minutesOfDay) {
        return date.atTime(LocalTime.of(minutesOfDay / 60, minutesOfDay % 60))
                .atZone(java.time.ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
    }

    @NonNull
    private static String formatMinutes(int minutesOfDay) {
        return TIME_FORMAT.format(LocalTime.of(minutesOfDay / 60, minutesOfDay % 60));
    }

    @NonNull
    private static List<Integer> toIntegerList(@NonNull int[] values) {
        int[] sorted = values.clone();
        Arrays.sort(sorted);

        List<Integer> result = new ArrayList<>(sorted.length);
        for (int value : sorted) {
            if (value >= 1 && value <= 7 && !result.contains(value)) {
                result.add(value);
            }
        }
        return result;
    }

    // ---------------------------------------------------------- saved state

    private static final String DRAFT_START = "draftStartMinutes";
    private static final String DRAFT_END = "draftEndMinutes";
    private static final String DRAFT_RECURRENCE = "draftRecurrence";
    private static final String DRAFT_WEEKDAYS = "draftWeekdays";
    private static final String DRAFT_CUSTOM_DATES = "draftCustomDates";
    private static final String DRAFT_REPEAT_START = "draftRepeatStart";
    private static final String DRAFT_REPEAT_END = "draftRepeatEnd";
    private static final String DRAFT_TITLE = "draftTitle";
    private static final String DRAFT_NOTE = "draftNote";
}
