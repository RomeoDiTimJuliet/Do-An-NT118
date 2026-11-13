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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Luoi ngay cua mot thang, 7 cot, bat dau tu thu 2.
 *
 * <p>O khong thuoc thang dang xem thi de trong (khong ve so) — giong cach cac
 * app lich native thuong lam, va tranh nguoi dung bam nham sang thang khac.
 *
 * <p>Danh dau bang background/textStyle dong thay vi them drawable moi:
 * <ul>
 *   <li>hom nay: nen tron xanh dam, chu trang dam;</li>
 *   <li>ngay dang chon: nen xanh nhat, chu xanh dam;</li>
 *   <li>ngay co su kien: chu dam, mau dam hon ngay thuong.</li>
 * </ul>
 */
public final class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayHolder> {

    /** Callback khi nguoi dung bam mot ngay hop le. */
    public interface OnDayClickListener {
        void onDayClick(@NonNull LocalDate day);
    }

    private static final int COLOR_TEXT = 0xff19243e;
    private static final int COLOR_MUTED = 0xff5f6b84;
    private static final int COLOR_BLUE = 0xff0e5eb7;
    private static final int COLOR_BLUE_LIGHT = 0xffe9f4ff;
    private static final int COLOR_WHITE = 0xffffffff;

    private final List<LocalDate> cells = new ArrayList<>();
    private final Set<LocalDate> marked = new HashSet<>();

    @Nullable
    private LocalDate selected;
    @Nullable
    private OnDayClickListener listener;

    /**
     * Dung lai luoi cho {@code month}.
     *
     * @param markedDays ngay co su kien (chi cac ngay cua thang nay)
     */
    public void submit(
            @NonNull YearMonth month,
            @Nullable LocalDate selectedDay,
            @NonNull List<LocalDate> markedDays
    ) {

        cells.clear();
        marked.clear();
        marked.addAll(markedDays);
        selected = selectedDay;

        // Thang bat dau tu thu 2: cot 0 = thu 2 ... cot 6 = chu nhat.
        int leadingBlanks = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < leadingBlanks; i++) {
            cells.add(null);
        }
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            cells.add(month.atDay(day));
        }
        notifyDataSetChanged();
    }

    public void setOnDayClickListener(@Nullable OnDayClickListener listener) {
        this.listener = listener;
    }

    @Override
    public int getItemCount() {
        return cells.size();
    }

    @Nullable
    public LocalDate getItem(int position) {
        return position >= 0 && position < cells.size() ? cells.get(position) : null;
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
                binding.tvCalendarDayNumberRoot.setTypeface(null, Typeface.NORMAL);
                return;
            }

            binding.tvCalendarDayNumberRoot.setText(String.valueOf(day.getDayOfMonth()));
            binding.tvCalendarDayNumberRoot.setClickable(true);

            boolean isToday = day.equals(LocalDate.now());
            boolean isSelected = day.equals(selected);
            boolean hasEvent = marked.contains(day);

            if (isToday) {
                binding.tvCalendarDayNumberRoot.setBackground(pill(COLOR_BLUE));
                binding.tvCalendarDayNumberRoot.setTextColor(COLOR_WHITE);
                binding.tvCalendarDayNumberRoot.setTypeface(null, Typeface.BOLD);
            } else if (isSelected) {
                binding.tvCalendarDayNumberRoot.setBackground(pill(COLOR_BLUE_LIGHT));
                binding.tvCalendarDayNumberRoot.setTextColor(COLOR_BLUE);
                binding.tvCalendarDayNumberRoot.setTypeface(null, Typeface.BOLD);
            } else {
                binding.tvCalendarDayNumberRoot.setBackground(null);
                binding.tvCalendarDayNumberRoot.setTextColor(hasEvent ? COLOR_TEXT : COLOR_MUTED);
                binding.tvCalendarDayNumberRoot.setTypeface(
                        null, hasEvent ? Typeface.BOLD : Typeface.NORMAL);
            }

            binding.tvCalendarDayNumberRoot.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDayClick(day);
                }
            });
        }

        /**
         * Nen bo goc tron hoan toan (cao bang rong ~ 32dp nen hinh tron).
         *
         * <p>Dung {@link GradientDrawable} dong thay vi them drawable XML moi:
         * mau phu thuoc trang thai (hom nay / dang chon), va chi co 2 trang thai.
         */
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