package com.doan.studyy.features.calendar.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.doan.studyy.R;
import com.doan.studyy.core.base.BaseScreenFragment;
import com.doan.studyy.databinding.S06CalendarAdjustTimeItemBinding;

/**
 * Man hinh chon gio (module 6).
 *
 * <p>Layout goc la ba cot "cuon" (gio / phut / giay) voi so o tren va duoi. Thay
 * vi chi hien thi so tinh, moi cot bam duoc: bam vao so dang chon de mo
 * {@link android.app.TimePickerDialog} cua he dieu hanh, con hai so lan can
 * bam de tang/giam nhanh mot don vi.
 *
 * <p>Ket qua duoc tra ve man hinh truoc qua
 * {@code previousBackStackEntry.savedStateHandle}, kem theo truong thoi gian
 * ({@link CalendarNavArgs#RESULT_TIME_TARGET}) de man nhan biet day la gio bat
 * dau hay gio ket thuc. Sau khi ghi ket qua thi pop back stack.
 */
public final class CalendarAdjustTimeFragment extends BaseScreenFragment {

    /** Key luu trang thai banh xe khi view bi tao lai (xoay man hinh, doi theme). */
    private static final String STATE_HOUR = "wheelHour";
    private static final String STATE_MINUTE = "wheelMinute";
    private static final String STATE_SECOND = "wheelSecond";

    private S06CalendarAdjustTimeItemBinding binding;

    @Nullable
    private SavedStateHandle handle;

    private int hour;
    private int minute;
    private int second;

    @Nullable
    private String target;

    public CalendarAdjustTimeFragment() {
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = S06CalendarAdjustTimeItemBinding.bind(view);

        NavController navController = NavHostFragment.findNavController(this);
        handle = CalendarHandles.find(navController, R.id.cl_calendar_adjust_time_root);

        Bundle args = getArguments();
        hour = clamp(args == null ? 0 : args.getInt(CalendarNavArgs.ARG_HOUR, 0), 0, 23);
        minute = clamp(args == null ? 0 : args.getInt(CalendarNavArgs.ARG_MINUTE, 0), 0, 59);
        second = clamp(args == null ? 0 : args.getInt(CalendarNavArgs.ARG_SECOND, 0), 0, 59);
        target = args == null ? null : args.getString(CalendarNavArgs.ARG_TIME_TARGET);

        restoreState();
        render();
        setupListeners();
    }

    @Override
    public void onDestroyView() {
        saveState();
        super.onDestroyView();
        binding = null;
    }

    // ------------------------------------------------------------------- state

    /** Doc lai gio dang chinh khi view bi tao lai; arguments chi la gia tri dau. */
    private void restoreState() {
        if (handle == null) {
            return;
        }

        Integer savedHour = handle.get(STATE_HOUR);
        if (savedHour != null) {
            hour = clamp(savedHour, 0, 23);
        }

        Integer savedMinute = handle.get(STATE_MINUTE);
        if (savedMinute != null) {
            minute = clamp(savedMinute, 0, 59);
        }

        Integer savedSecond = handle.get(STATE_SECOND);
        if (savedSecond != null) {
            second = clamp(savedSecond, 0, 59);
        }
    }

    private void saveState() {
        if (handle == null) {
            return;
        }

        handle.set(STATE_HOUR, hour);
        handle.set(STATE_MINUTE, minute);
        handle.set(STATE_SECOND, second);
    }

    // ------------------------------------------------------------------ setup

    private void setupListeners() {
        binding.npCalendarHour.setMinValue(0);
        binding.npCalendarHour.setMaxValue(23);
        binding.npCalendarHour.setFormatter(CalendarAdjustTimeFragment::twoDigits);
        binding.npCalendarHour.setOnValueChangedListener((picker, oldVal, newVal) -> hour = newVal);

        binding.npCalendarMinute.setMinValue(0);
        binding.npCalendarMinute.setMaxValue(59);
        binding.npCalendarMinute.setFormatter(CalendarAdjustTimeFragment::twoDigits);
        binding.npCalendarMinute.setOnValueChangedListener((picker, oldVal, newVal) -> minute = newVal);

        binding.npCalendarSecond.setMinValue(0);
        binding.npCalendarSecond.setMaxValue(59);
        binding.npCalendarSecond.setFormatter(CalendarAdjustTimeFragment::twoDigits);
        binding.npCalendarSecond.setOnValueChangedListener((picker, oldVal, newVal) -> second = newVal);

        binding.btnCalendarSave.setOnClickListener(v -> deliverResult());
    }

    // ----------------------------------------------------------------- render

    private void render() {
        if (binding == null) {
            return;
        }

        binding.npCalendarHour.setValue(hour);
        binding.npCalendarMinute.setValue(minute);
        binding.npCalendarSecond.setValue(second);
    }

    // ---------------------------------------------------------------- result

    /**
     * Ghi gio vua chon vao {@code savedStateHandle} cua man hinh truoc roi lui.
     */
    private void deliverResult() {
        NavController navController = NavHostFragment.findNavController(this);
        NavBackStackEntry previous = navController.getPreviousBackStackEntry();

        if (previous != null) {
            previous.getSavedStateHandle().set(CalendarNavArgs.RESULT_HOUR, hour);
            previous.getSavedStateHandle().set(CalendarNavArgs.RESULT_MINUTE, minute);
            previous.getSavedStateHandle().set(CalendarNavArgs.RESULT_SECOND, second);

            if (target != null) {
                previous.getSavedStateHandle().set(CalendarNavArgs.RESULT_TIME_TARGET, target);
            }
        }

        navController.popBackStack();
    }

    // ------------------------------------------------------------------ wheel

    private static int clamp(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    @NonNull
    private static String twoDigits(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }
}