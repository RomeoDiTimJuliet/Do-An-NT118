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
import com.doan.studyy.features.calendar.data.CalendarRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Man hinh tao su kien (module 6).
 *
 * <p>Trang thai nhap duoc giu trong {@link SavedStateHandle} cua chinh man hinh
 * nay (khong phai bien instance): khi mo man chon gio / lap lai, Fragment bi huy
 * va tao lai khi quay ve, nen du lieu phai nam o cho song lau hon view.
 */
public final class CalendarCreateEventFragment extends BaseScreenFragment {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());

    /** Phut trong ngay cua gio mac dinh khi mo man hinh. */
    private static final int DEFAULT_START_MINUTES = 9 * 60;
    private static final int DEFAULT_END_MINUTES = 10 * 60;

    private S06CalendarCreateEventFragmentBinding binding;
    private CalendarRepository repository;
    private SavedStateHandle handle;

    /** Ngay cua su kien, lay tu man lich. */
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

        // Man hinh bi huy view khi mo man chon gio / lap lai, nen chu da nhap
        // phai duoc cat vao savedState truoc khi roi di — neu khong nguoi dung
        // quay ve se thay form trong.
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

        binding.tvCalendarStartTime.setOnClickListener(v -> {
            saveTextFields();
            openTimePicker(navController, CalendarNavArgs.TIME_TARGET_START);
        });
        binding.btnCalendarStartTime.setOnClickListener(v -> {
            saveTextFields();
            openTimePicker(navController, CalendarNavArgs.TIME_TARGET_START);
        });

        binding.tvCalendarEndTime.setOnClickListener(v -> {
            saveTextFields();
            openTimePicker(navController, CalendarNavArgs.TIME_TARGET_END);
        });
        binding.btnCalendarEndTime.setOnClickListener(v -> {
            saveTextFields();
            openTimePicker(navController, CalendarNavArgs.TIME_TARGET_END);
        });

        binding.btnCalendarRecurrence.setOnClickListener(v -> {
            saveTextFields();
            openRecurrence(navController);
        });
        binding.flCalendarReminderCard.setOnClickListener(v ->
                Toast.makeText(requireContext(), R.string.toast_calendar_reminder_soon, Toast.LENGTH_SHORT).show());
        binding.btnBack.setOnClickListener(v -> navController.popBackStack());
        binding.btnCalendarSave.setOnClickListener(v -> saveEvent(navController));
    }

    @Override
    public void onDestroyView() {
        // Luu lai chu da nhap truoc khi view bi huy (mo man chon gio/lap lai,
        // hoac roi man hinh bang phim Back).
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

    /** Dat gia tri mac dinh cho lan mo dau tien. */
    private void initializeDraft() {
        if (handle.get(DRAFT_START) == null) {
            handle.set(DRAFT_START, DEFAULT_START_MINUTES);
        }
        if (handle.get(DRAFT_END) == null) {
            handle.set(DRAFT_END, DEFAULT_END_MINUTES);
        }
        if (handle.get(DRAFT_RECURRENCE) == null) {
            handle.set(DRAFT_RECURRENCE, CalendarEvent.Recurrence.NONE.name());
        }
        if (handle.get(DRAFT_WEEKDAYS) == null) {
            handle.set(DRAFT_WEEKDAYS, new int[0]);
        }
    }

    /**
     * Doc ket qua tu man chon gio / lap lai.
     *
     * <p>Man hinh nay bi tao lai khi quay ve nen chi can doc mot lan trong
     * {@code onViewCreated}, roi xoa key de lan sau khong ap dung lai gia tri cu.
     */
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

        // Da ap dung xong: xoa de khong ap dung lai khi man hinh duoc tao lai vi
        // ly do khac (xoay man hinh, doi theme...).
        handle.remove(CalendarNavArgs.RESULT_HOUR);
        handle.remove(CalendarNavArgs.RESULT_MINUTE);
        handle.remove(CalendarNavArgs.RESULT_TIME_TARGET);
        handle.remove(CalendarNavArgs.ARG_TIME_TARGET);
        handle.remove(CalendarNavArgs.RESULT_RECURRENCE);
        handle.remove(CalendarNavArgs.RESULT_WEEKDAYS);
    }

    // ----------------------------------------------------------------- render

    /** Dien lai ten / ghi chu da nhap khi view duoc tao lai. */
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

    /** Cat ten / ghi chu vao {@link SavedStateHandle} truoc khi roi man hinh. */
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

        CalendarEvent.Recurrence recurrence = currentRecurrence();
        int label;

        switch (recurrence) {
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

        CalendarEvent event = CalendarEvent.create(
                title,
                note == null || note.isEmpty() ? null : note,
                millisAt(startMinutes),
                millisAt(endMinutes)
        );
        event.setRecurrence(currentRecurrence());
        event.setWeekdays(toIntegerList(currentWeekdays()));
        event.setColorKey(0);

        repository.save(event);

        Toast.makeText(requireContext(),
                R.string.msg_calendar_event_saved, Toast.LENGTH_SHORT).show();

        goBackToCalendar(navController);
    }

    /**
     * Quay ve man lich.
     *
     * <p>Uu tien {@code popBackStack()} vi man lich nam ngay duoi trong back
     * stack va tu doc lai du lieu trong {@code onResume()}. Chi khi khong con
     * man lich nao (vi du mo thang man tao bang deep link) moi navigate kem
     * {@code popUpTo} de khong chong them mot ban sao.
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

    private int startMinutes() {
        Integer value = handle.get(DRAFT_START);
        return value == null ? DEFAULT_START_MINUTES : value;
    }

    private int endMinutes() {
        Integer value = handle.get(DRAFT_END);
        return value == null ? DEFAULT_END_MINUTES : value;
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
            // Gia tri la do phien ban cu / du lieu sua tay: quay ve mac dinh thay
            // vi crash man hinh tao su kien.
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
    private static final String DRAFT_TITLE = "draftTitle";
    private static final String DRAFT_NOTE = "draftNote";
}