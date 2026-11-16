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
import com.doan.studyy.features.calendar.data.CalendarRepository;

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
 * Man hinh dieu chinh / xoa su kien (module 6).
 *
 * <p>Nhan {@code eventId} tu arguments. Du lieu nhap (gio, kieu lap) nam trong
 * {@link SavedStateHandle} cua man hinh nay de khong mat khi mo man chon gio /
 * lap lai roi quay ve.
 */
public final class CalendarAdjustFragment extends BaseScreenFragment {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());

    private static final String DRAFT_START = "draftStartMinutes";
    private static final String DRAFT_END = "draftEndMinutes";
    private static final String DRAFT_RECURRENCE = "draftRecurrence";
    private static final String DRAFT_WEEKDAYS = "draftWeekdays";
    private static final String DRAFT_TITLE = "draftTitle";
    private static final String DRAFT_NOTE = "draftNote";

    private S06CalendarAdjustFragmentBinding binding;
    private CalendarRepository repository;
    private SavedStateHandle handle;

    @Nullable
    private CalendarEvent event;

    /** Ngay cua su kien, giu nguyen khi chi doi gio. */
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
            // Su kien bi xoa tu noi khac (hoac mo man hinh bang deep link sai):
            // bao ro va dong man hinh thay vi hien thi form rong kho hieu.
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

        // Giu chu da sua khi mo man chon gio / lap lai roi quay ve: view bi huy
        // nen khong the dua vao noi dung EditText con nguyen.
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

    /** Lan dau mo man hinh: lay gio / kieu lap tu su kien that. */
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
            // Su kien vat qua nua dem: tren form chi hien thi gio, nen dat gio
            // ket thuc = 23:59 de nguoi dung thay duoc va sua duoc.
            endMinutes = 23 * 60 + 59;
        }

        handle.set(DRAFT_START, startMinutes);
        handle.set(DRAFT_END, endMinutes);
        handle.set(DRAFT_RECURRENCE, event.getRecurrence().name());
        handle.set(DRAFT_WEEKDAYS, toIntArray(event.getWeekdays()));
        handle.set(DRAFT_TITLE, event.getTitle());
        handle.set(DRAFT_NOTE, event.getNote() == null ? "" : event.getNote());
    }

    /** Doc ket qua tu man chon gio / lap lai, roi xoa key. */
    private void applyPickerResults() {
        Integer hour = handle.get(CalendarNavArgs.RESULT_HOUR);
        Integer minute = handle.get(CalendarNavArgs.RESULT_MINUTE);

        // Man chon gio gui kem truong thoi gian cua no; neu vi ly do nao do
        // khong co, dung lua chon da luu luc mo man hinh.
        String target = handle.get(CalendarNavArgs.RESULT_TIME_TARGET);
        if (target == null) {
            target = handle.get(CalendarNavArgs.ARG_TIME_TARGET);
        }

        if (hour != null && minute != null) {
            int minutesOfDay = hour * 60 + minute;
            if (CalendarNavArgs.TIME_TARGET_END.equals(target)) {
                handle.set(DRAFT_END, minutesOfDay);
            } else {
                handle.set(DRAFT_START, minutesOfDay);
            }
        }

        String recurrence = handle.get(CalendarNavArgs.RESULT_RECURRENCE);
        if (recurrence != null) {
            handle.set(DRAFT_RECURRENCE, recurrence);
        }

        int[] weekdays = handle.get(CalendarNavArgs.RESULT_WEEKDAYS);
        if (weekdays != null) {
            handle.set(DRAFT_WEEKDAYS, weekdays);
        }

        handle.remove(CalendarNavArgs.RESULT_HOUR);
        handle.remove(CalendarNavArgs.RESULT_MINUTE);
        handle.remove(CalendarNavArgs.RESULT_TIME_TARGET);
        handle.remove(CalendarNavArgs.ARG_TIME_TARGET);
        handle.remove(CalendarNavArgs.RESULT_RECURRENCE);
        handle.remove(CalendarNavArgs.RESULT_WEEKDAYS);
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

    /** Gia tri nhap dang do (neu co) thay vi gia tri goc cua su kien. */
    @NonNull
    private String draftText(@NonNull String key, @NonNull String fallback) {
        String value = handle.get(key);
        return value == null ? fallback : value;
    }

    /** Cat ten / ghi chu vao {@link SavedStateHandle} truoc khi view bi huy. */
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

    private void renderRecurrence() {
        if (binding == null) {
            return;
        }

        int label;
        switch (currentRecurrence()) {
            case DAILY:
                label = R.string.hint_calendar_recurrence_daily;
                break;
            case WEEKLY:
                label = R.string.hint_calendar_recurrence_weekly;
                break;
            case CUSTOM:
                label = R.string.hint_calendar_recurrence_custom;
                break;
            case NONE:
            default:
                label = R.string.hint_calendar_recurrence_none;
                break;
        }

        binding.tvCalendarRecurrenceValue.setText(label);
    }

    // ---------------------------------------------------------------- actions

    private void setupTimePickers(@NonNull NavController navController) {
        binding.btnCalendarStartTime.setOnClickListener(v ->
                openTimePicker(navController, CalendarNavArgs.TIME_TARGET_START));
        binding.tvCalendarStartTimeValue.setOnClickListener(v ->
                openTimePicker(navController, CalendarNavArgs.TIME_TARGET_START));

        binding.btnCalendarEndTime.setOnClickListener(v ->
                openTimePicker(navController, CalendarNavArgs.TIME_TARGET_END));
        binding.tvCalendarEndTimeValue.setOnClickListener(v ->
                openTimePicker(navController, CalendarNavArgs.TIME_TARGET_END));
    }

    private void setupActions(@NonNull NavController navController) {
        binding.btnCalendarRecurrence.setOnClickListener(v -> openRecurrence(navController));
        binding.flCalendarReminderCard.setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.toast_calendar_reminder_soon, Toast.LENGTH_SHORT).show());
        binding.btnBack.setOnClickListener(v -> navController.popBackStack());
        binding.btnCalendarSave.setOnClickListener(v -> saveEvent(navController));
        binding.btnCalendarDelete.setOnClickListener(v -> confirmDelete(navController));
    }

    private void openTimePicker(
            @NonNull NavController navController,
            @NonNull String target
    ) {
        int minutes = CalendarNavArgs.TIME_TARGET_END.equals(target)
                ? endMinutes()
                : startMinutes();

        handle.set(CalendarNavArgs.ARG_TIME_TARGET, target);

        Bundle args = new Bundle();
        args.putInt(CalendarNavArgs.ARG_HOUR, minutes / 60);
        args.putInt(CalendarNavArgs.ARG_MINUTE, minutes % 60);
        args.putInt(CalendarNavArgs.ARG_SECOND, 0);
        args.putString(CalendarNavArgs.ARG_TIME_TARGET, target);

        NavRoutes.navigate(
                navController,
                R.id.cl_calendar_adjust_time_root,
                null,
                args
        );
    }

    private void openRecurrence(@NonNull NavController navController) {
        Bundle args = new Bundle();
        args.putString(CalendarNavArgs.ARG_RECURRENCE, currentRecurrence().name());
        args.putIntArray(CalendarNavArgs.ARG_WEEKDAYS, currentWeekdays());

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

        event.setTitle(title);
        event.setNote(note == null || note.isEmpty() ? null : note);
        event.setStartMillis(millisAt(startMinutes));
        event.setEndMillis(millisAt(endMinutes));
        event.setRecurrence(currentRecurrence());
        event.setWeekdays(toIntegerList(currentWeekdays()));

        repository.save(event);

        Toast.makeText(requireContext(),
                R.string.msg_calendar_event_saved, Toast.LENGTH_SHORT).show();

        goBackToCalendar(navController);
    }

    /** Hoi xac nhan roi xoa that, sau do ve man lich. */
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

        // Pop het cac man trung gian (man dieu chinh co the duoc mo tu man lich
        // hoac tu man tao). PopBackStack() chi lui mot buoc, du cho luong thuong
        // dung: lich -> dieu chinh -> (chon gio) -> lui ve.
        if (!navController.popBackStack(R.id.cl_calendar_events_root, false)) {
            navController.popBackStack();
        }
    }

    // ------------------------------------------------------------------ draft

    private int startMinutes() {
        Integer value = handle.get(DRAFT_START);
        return value == null ? 9 * 60 : value;
    }

    private int endMinutes() {
        Integer value = handle.get(DRAFT_END);
        return value == null ? 10 * 60 : value;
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

    private long millisAt(int minutesOfDay) {
        return day.atTime(LocalTime.of(minutesOfDay / 60, minutesOfDay % 60))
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