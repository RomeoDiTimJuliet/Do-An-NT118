package com.doan.studyy.features.calendar.ui;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.databinding.S06CalendarDayNumberItemBinding;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Lưới tháng ở màn "Lặp lại": bấm vào một ngày để chọn / bỏ chọn ngày cụ thể.
 *
 * <p>Dữ liệu là tập các {@link LocalDate} (ngày/tháng/năm), nên chọn 20/11 không
 * kéo theo các thứ hai khác. Ngày đã qua bị làm mờ và không bấm được.
 */
public final class CalendarWeekdayMonthAdapter
        extends RecyclerView.Adapter<CalendarWeekdayMonthAdapter.DayHolder> {

    /** Callback khi người dùng bấm một ngày. */
    public interface OnDateClickListener {
        void onDateClick(@NonNull LocalDate date);
    }

    private static final int COLOR_TEXT = 0xff19243e;
    private static final int COLOR_MUTED = 0xff5f6b84;
    private static final int COLOR_DISABLED = 0xffb8c0d0;
    private static final int COLOR_BLUE = 0xff0e5eb7;
    private static final int COLOR_BLUE_LIGHT = 0xffe9f4ff;
    private static final int COLOR_WHITE = 0xffffffff;

    private final List<LocalDate> cells = new ArrayList<>();
    private final Set<LocalDate> selectedDates;

    @Nullable
    private OnDateClickListener listener;

    /** Coi lựa chọn có hiệu lực hay không (chỉ khi kiểu lặp là "tùy chọn"). */
    private boolean highlightEnabled;

    public CalendarWeekdayMonthAdapter(
            @NonNull YearMonth month,
            @NonNull Set<LocalDate> selectedDates
    ) {
        this.selectedDates = selectedDates;
        rebuild(month);
    }

    /** Dùng lại lưới cho tháng khác. */
    public void rebuild(@NonNull YearMonth month) {
        cells.clear();

        int leadingBlanks = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < leadingBlanks; i++) {
            cells.add(null);
        }
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            cells.add(month.atDay(day));
        }
        notifyDataSetChanged();
    }

    public void setListener(@Nullable OnDateClickListener listener) {
        this.listener = listener;
    }

    public void setHighlightEnabled(boolean enabled) {
        if (highlightEnabled != enabled) {
            highlightEnabled = enabled;
            notifyDataSetChanged();
        }
    }

    /** Vẽ lại khi tập ngày đã chọn thay đổi. */
    public void refreshSelection() {
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return cells.size();
    }

    @NonNull
    @Override
    public DayHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        S06CalendarDayNumberItemBinding binding = S06CalendarDayNumberItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new DayHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull DayHolder holder, int position) {
        holder.bind(cells.get(position));
    }

    final class DayHolder extends RecyclerView.ViewHolder {

        private final S06CalendarDayNumberItemBinding binding;

        DayHolder(@NonNull S06CalendarDayNumberItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@Nullable LocalDate day) {
            if (day == null) {
                binding.tvCalendarDayNumberRoot.setText("");
                binding.tvCalendarDayNumberRoot.setBackground(null);
                binding.tvCalendarDayNumberRoot.setOnClickListener(null);
                binding.tvCalendarDayNumberRoot.setClickable(false);
                return;
            }

            LocalDate today = LocalDate.now();
            boolean past = day.isBefore(today);
            boolean isToday = day.equals(today);
            boolean selected = highlightEnabled && selectedDates.contains(day);

            binding.tvCalendarDayNumberRoot.setText(String.valueOf(day.getDayOfMonth()));
            binding.tvCalendarDayNumberRoot.setClickable(!past);

            if (selected) {
                binding.tvCalendarDayNumberRoot.setBackground(pill(COLOR_BLUE));
                binding.tvCalendarDayNumberRoot.setTextColor(COLOR_WHITE);
                binding.tvCalendarDayNumberRoot.setTypeface(null, Typeface.BOLD);
            } else if (isToday) {
                binding.tvCalendarDayNumberRoot.setBackground(pill(COLOR_BLUE_LIGHT));
                binding.tvCalendarDayNumberRoot.setTextColor(COLOR_BLUE);
                binding.tvCalendarDayNumberRoot.setTypeface(null, Typeface.BOLD);
            } else {
                binding.tvCalendarDayNumberRoot.setBackground(null);
                binding.tvCalendarDayNumberRoot.setTextColor(past
                        ? COLOR_DISABLED
                        : (highlightEnabled ? COLOR_TEXT : COLOR_MUTED));
                binding.tvCalendarDayNumberRoot.setTypeface(null, Typeface.NORMAL);
            }

            if (past) {
                binding.tvCalendarDayNumberRoot.setOnClickListener(null);
                return;
            }

            binding.tvCalendarDayNumberRoot.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDateClick(day);
                }
            });
        }

        private GradientDrawable pill(int color) {
            GradientDrawable drawable = new GradientDrawable();
            drawable.setShape(GradientDrawable.RECTANGLE);
            drawable.setColor(color);
            drawable.setCornerRadius(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 16f,
                    binding.getRoot().getResources().getDisplayMetrics()));
            return drawable;
        }
    }
}
