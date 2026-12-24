package com.doan.studyy.features.calendar.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.core.navigation.NavRoutes;
import com.doan.studyy.databinding.S06CalendarAdjustFragmentBinding;
import com.doan.studyy.features.calendar.data.CalendarEvent;
import com.doan.studyy.features.calendar.data.CalendarRecurrence;
import com.doan.studyy.features.calendar.data.CalendarRepository;
import com.doan.studyy.features.calendar.data.CalendarEventDefaults;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Màn hình điều chỉnh / xóa sự kiện (module 6).
 *
 * <p>Nhận {@code eventId} từ arguments. Dữ liệu nhập (giờ, kiểu lặp) nằm trong
 * {@link SavedStateHandle} của màn hình này để không mất khi mở màn chọn giờ /
 * lặp lại rồi quay về.
 */
public final class CalendarAdjustFragment extends BaseScreenFragment {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());

    private static final String DRAFT_START = "draftStartMinutes";
    private static final String DRAFT_END = "draftEndMinutes";
    private static final String DRAFT_RECURRENCE = "draftRecurrence";
    private static final String DRAFT_WEEKDAYS = "draftWeekdays";
    private static final String DRAFT_CUSTOM_DATES = "draftCustomDates";
    private static final String DRAFT_REPEAT_START = "draftRepeatStart";
    private static final String DRAFT_REPEAT_END = "draftRepeatEnd";
    private static final String DRAFT_TITLE = "draftTitle";
    private static final String DRAFT_NOTE = "draftNote";

    private S06CalendarAdjustFragmentBinding binding;
    private CalendarRepository repository;
    private SavedStateHandle handle;

    @Nullable
    private CalendarEvent event;

    /** Ngày của sự kiện, giữ nguyên khi chỉ đổi giờ. */
    private LocalDate day = LocalDate.now();

    public CalendarAdjustFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarAdjustFragmentBinding.bind(view);
        repository = CalendarRepository.get(requireContext());

        NavController navController = NavHostFragment.findNavController(this);
        handle = CalendarHandles.findOr(
                navController,
                R.id.cl_calendar_adjust_root,
                new SavedStateHandle()
        );

        String eventId = getArguments() == null
                ? null
                : getArguments().getString(CalendarNavArgs.ARG_EVENT_ID);

        event = repository.findById(eventId);

        if (event == null) {
            // Sự kiện bị xóa từ nơi khác (hoặc mở màn hình bằng deep link sai):
            // báo rõ và đóng màn hình thay vì hiển thị form rỗng khó hiểu.
            Toast.makeText(requireContext(),
                    R.string.msg_calendar_event_not_found, Toast.LENGTH_SHORT).show();
            navController.popBackStack();
            return;
        }

        day = Instant.ofEpochMilli(event.getStartMillis())
                .atZone(ZoneId.systemDefault())
                .toLocalDate();

        initializeDraft();
        applyPickerResults();

        bindForm();
        renderRecurrence();
        renderReminder();

        // Giữ chữ đã sửa khi mở màn chọn giờ / lặp lại rồi quay về: view bị hủy
        // nên không thể dựa vào nội dung EditText còn nguyên.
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

        setupTimePickers(navController);
        setupActions(navController);
    }

    @Override
    public void onDestroyView() {
        saveTextFields();
        super.onDestroyView();
        binding = null;
    }

    // ------------------------------------------------------------------ state

    /** Lần đầu mở màn hình: lấy giờ / kiểu lặp từ sự kiện thật. */
    private void initializeDraft() {
        if (event == null || handle.get(DRAFT_START) != null) {
            return;
        }

        ZoneId zone = ZoneId.systemDefault();
        LocalTime start = Instant.ofEpochMilli(event.getStartMillis()).atZone(zone).toLocalTime();
        LocalTime end = Instant.ofEpochMilli(event.getEndMillis()).atZone(zone).toLocalTime();

        int startMinutes = start.getHour() * 60 + start.getMinute();
        int endMinutes = end.getHour() * 60 + end.getMinute();

        if (endMinutes <= startMinutes) {
            // Sự kiện vắt qua nửa đêm: trên form chỉ hiển thị giờ, nên đặt giờ
            // kết thúc = 23:59 để người dùng thấy được và sửa được.
            endMinutes = 23 * 60 + 59;
        }

        handle.set(DRAFT_START, startMinutes);
        handle.set(DRAFT_END, endMinutes);
        handle.set(DRAFT_RECURRENCE, event.getRecurrence().name());
        handle.set(DRAFT_WEEKDAYS, toIntArray(event.getWeekdays()));
        List<LocalDate> dates = event.getCustomDates();
        long[] epochs = new long[dates.size()];
        for (int i = 0; i < epochs.length; i++) {
            epochs[i] = dates.get(i).toEpochDay();
        }
        handle.set(DRAFT_CUSTOM_DATES, epochs);
        handle.set(DRAFT_REPEAT_START, day.toEpochDay());
        LocalDate until = event.getRepeatUntil();
        handle.set(DRAFT_REPEAT_END,
                until == null ? CalendarNavArgs.NO_DATE : until.toEpochDay());
        handle.set(DRAFT_TITLE, event.getTitle());
        handle.set(DRAFT_NOTE, event.getNote() == null ? "" : event.getNote());
        handle.set(DRAFT_REMINDER,
                event.getReminderMinutes() == null ? NO_REMINDER : event.getReminderMinutes());
    }

    /** Đọc kết quả từ màn lặp lại, rồi xóa key. */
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

        handle.remove(CalendarNavArgs.RESULT_RECURRENCE);
        handle.remove(CalendarNavArgs.RESULT_WEEKDAYS);
        handle.remove(CalendarNavArgs.RESULT_CUSTOM_DATES);
        handle.remove(CalendarNavArgs.RESULT_REPEAT_START);
        handle.remove(CalendarNavArgs.RESULT_REPEAT_END);
    }

    // ----------------------------------------------------------------- render

    private void bindForm() {
        if (binding == null || event == null) {
            return;
        }

        binding.etCalendarEventName.setText(
                draftText(DRAFT_TITLE, event.getTitle()));
        binding.etCalendarEventNote.setText(
                draftText(DRAFT_NOTE, event.getNote() == null ? "" : event.getNote()));
        binding.tvCalendarStartTimeValue.setText(formatMinutes(startMinutes()));
        binding.tvCalendarEndTimeValue.setText(formatMinutes(endMinutes()));
    }

    /** Giá trị nhập dang dở (nếu có) thay vì giá trị gốc của sự kiện. */
    @NonNull
    private String draftText(@NonNull String key, @NonNull String fallback) {
        String value = handle.get(key);
        return value == null ? fallback : value;
    }

    /** Cất tên / ghi chú vào {@link SavedStateHandle} trước khi view bị hủy. */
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

    private void setupTimePickers(@NonNull NavController navController) {
        binding.btnCalendarStartTime.setOnClickListener(v ->
                showTimeDialog(CalendarNavArgs.TIME_TARGET_START));
        binding.tvCalendarStartTimeValue.setOnClickListener(v ->
                showTimeDialog(CalendarNavArgs.TIME_TARGET_START));

        binding.btnCalendarEndTime.setOnClickListener(v ->
                showTimeDialog(CalendarNavArgs.TIME_TARGET_END));
        binding.tvCalendarEndTimeValue.setOnClickListener(v ->
                showTimeDialog(CalendarNavArgs.TIME_TARGET_END));
    }

    private void setupActions(@NonNull NavController navController) {
        binding.btnCalendarRecurrence.setOnClickListener(v -> openRecurrence(navController));
        binding.flCalendarReminderCard.setOnClickListener(v ->
                CalendarReminderDialog.show(requireContext(), currentReminder(), minutes -> {
                    handle.set(DRAFT_REMINDER, minutes == null ? NO_REMINDER : minutes);
                    renderReminder();
                }));
        binding.btnBack.setOnClickListener(v -> navController.popBackStack());
        binding.btnCalendarSave.setOnClickListener(v -> saveEvent(navController));
        binding.btnCalendarDelete.setOnClickListener(v -> confirmDelete(navController));
    }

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
                        if (endMinutes() <= minutes) {
                            handle.set(DRAFT_END, Math.min(minutes + 60, 24 * 60 - 1));
                        }
                    }
                    binding.tvCalendarStartTimeValue.setText(formatMinutes(startMinutes()));
                    binding.tvCalendarEndTimeValue.setText(formatMinutes(endMinutes()));
                }
        );
    }

    /** Ngày bắt đầu chuỗi lặp do người dùng chọn; không bị đẩy ra khỏi quá khứ. */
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
        if (event == null) {
            return;
        }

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

        if (recurrence != CalendarEvent.Recurrence.WEEKLY
                && recurrence != CalendarEvent.Recurrence.CUSTOM) {
            weekdays = new ArrayList<>();
        }

        if (repeatEnd != null && repeatEnd.isBefore(startDay)) {
            Toast.makeText(requireContext(),
                    R.string.msg_calendar_recurrence_no_occurrence, Toast.LENGTH_SHORT).show();
            return;
        }

        event.setTitle(title);
        event.setNote(note == null || note.isEmpty() ? null : note);
        event.setStartMillis(millisAt(startDay, startMinutes));
        event.setEndMillis(millisAt(startDay, endMinutes));
        event.setRecurrence(recurrence);
        event.setWeekdays(weekdays);
        event.setCustomDates(customDates);
        event.setRepeatUntil(repeatEnd);
        event.setReminderMinutes(currentReminder());

        repository.save(event);

        Toast.makeText(requireContext(),
                R.string.msg_calendar_event_saved, Toast.LENGTH_SHORT).show();

        goBackToCalendar(navController);
    }

    /** Hỏi xác nhận rồi xóa thật, sau đó về màn lịch. */
    private void confirmDelete(@NonNull NavController navController) {
        if (event == null) {
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.msg_calendar_delete_confirm_title)
                .setMessage(R.string.msg_calendar_delete_confirm_message)
                .setNegativeButton(R.string.btn_calendar_cancel, null)
                .setPositiveButton(R.string.btn_calendar_delete_confirm, (dialog, which) -> {
                    repository.delete(event.getId());
                    Toast.makeText(requireContext(),
                            R.string.msg_calendar_event_deleted, Toast.LENGTH_SHORT).show();
                    goBackToCalendar(navController);
                })
                .show();
    }

    private void goBackToCalendar(@NonNull NavController navController) {
        NavBackStackEntry events = navController.getPreviousBackStackEntry();
        if (events != null) {
            events.getSavedStateHandle().set(CalendarNavArgs.RESULT_RELOAD, true);
        }

        // Pop hết các màn trung gian (màn điều chỉnh có thể được mở từ màn lịch
        // hoặc từ màn tạo). PopBackStack() chỉ lùi một bước, đủ cho luồng thường
        // dùng: lịch -> điều chỉnh -> (chọn giờ) -> lùi về.
        if (!navController.popBackStack(R.id.cl_calendar_events_root, false)) {
            navController.popBackStack();
        }
    }

    // ------------------------------------------------------------------ draft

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
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
    }

    @NonNull
    private static String formatMinutes(int minutesOfDay) {
        return TIME_FORMAT.format(LocalTime.of(minutesOfDay / 60, minutesOfDay % 60));
    }

    @NonNull
    private static int[] toIntArray(@NonNull List<Integer> values) {
        int[] result = new int[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i);
        }
        return result;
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
}
