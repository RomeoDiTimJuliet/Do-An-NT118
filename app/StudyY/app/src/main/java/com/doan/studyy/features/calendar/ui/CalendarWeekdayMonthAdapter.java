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
 * Luoi thang o man "Lap lai": bam vao mot ngay de bat/tat thu cua ngay do.
 *
 * <p>Du lieu chi luu thu (1..7) chu khong luu ngay cu the, nen ca thang chi can
 * biet tuan tu nao dang duoc chon. Nho vay 4 thu 2 trong thang cung sang len
 * khi nguoi dung chon "thu 2".
 */
public final class CalendarWeekdayMonthAdapter
        extends RecyclerView.Adapter<CalendarWeekdayMonthAdapter.DayHolder> {

    /** Callback khi nguoi dung bam mot ngay; tham so la thu 1..7. */
    public interface OnWeekdayClickListener {
        void onWeekdayClick(int weekdayValue);
    }

    private static final int COLOR_TEXT = 0xff19243e;
    private static final int COLOR_MUTED = 0xff5f6b84;
    private static final int COLOR_BLUE = 0xff0e5eb7;
    private static final int COLOR_BLUE_LIGHT = 0xffe9f4ff;
    private static final int COLOR_WHITE = 0xffffffff;

    private final List<LocalDate> cells = new ArrayList<>();
    private final Set<Integer> selectedWeekdays;

    @Nullable
    private OnWeekdayClickListener listener;

    /** Coi lua chon thu co hieu luc hay khong (chi khi kieu lap la "tuy chon"). */
    private boolean highlightEnabled;

    public CalendarWeekdayMonthAdapter(
            @NonNull YearMonth month,
            @NonNull Set<Integer> selectedWeekdays
    ) {
        this.selectedWeekdays = selectedWeekdays;
        rebuild(month);
    }

    /** Dung lai luoi cho thang khac. */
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

    public void setListener(@Nullable OnWeekdayClickListener listener) {
        this.listener = listener;
    }

    public void setHighlightEnabled(boolean enabled) {
        if (highlightEnabled != enabled) {
            highlightEnabled = enabled;
            notifyDataSetChanged();
        }
    }

    /** Ve lai khi tap thu da chon thay doi. */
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

            int weekday = day.getDayOfWeek().getValue();
            boolean isToday = day.equals(LocalDate.now());
            boolean selected = highlightEnabled && selectedWeekdays.contains(weekday);

            binding.tvCalendarDayNumberRoot.setText(String.valueOf(day.getDayOfMonth()));
            binding.tvCalendarDayNumberRoot.setClickable(true);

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
                binding.tvCalendarDayNumberRoot.setTextColor(
                        highlightEnabled ? COLOR_TEXT : COLOR_MUTED);
                binding.tvCalendarDayNumberRoot.setTypeface(null, Typeface.NORMAL);
            }

            binding.tvCalendarDayNumberRoot.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onWeekdayClick(weekday);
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