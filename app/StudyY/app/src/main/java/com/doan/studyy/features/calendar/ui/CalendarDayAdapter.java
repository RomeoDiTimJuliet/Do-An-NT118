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
 * Lưới ngày của một tháng, 7 cột, bắt đầu từ thứ 2.
 *
 * <p>Ô không thuộc tháng đang xem thì để trống (không vẽ số) — giống cách các
 * app lịch native thường làm, và tránh người dùng bấm nhầm sang tháng khác.
 *
 * <p>Đánh dấu bằng background/textStyle động thay vì thêm drawable mới:
 * <ul>
 *   <li>hôm nay: nền tròn xanh đậm, chữ trắng đậm;</li>
 *   <li>ngày đang chọn: nền xanh nhạt, chữ xanh đậm;</li>
 *   <li>ngày có sự kiện: chữ đậm, màu đậm hơn ngày thường.</li>
 * </ul>
 */
public final class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayHolder> {

    /** Callback khi người dùng bấm một ngày hợp lệ. */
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
     * Dùng lại lưới cho {@code month}.
     *
     * @param markedDays ngày có sự kiện (chỉ các ngày của tháng này)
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

        // Tháng bắt đầu từ thứ 2: cột 0 = thứ 2 ... cột 6 = chủ nhật.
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
         * Nền bo góc tròn hoàn toàn (cao bằng rộng ~ 32dp nên hình tròn).
         *
         * <p>Dùng {@link GradientDrawable} động thay vì thêm drawable XML mới:
         * màu phụ thuộc trạng thái (hôm nay / đang chọn), và chỉ có 2 trạng thái.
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