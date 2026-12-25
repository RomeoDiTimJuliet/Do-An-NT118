package com.doan.studyy.features.calendar.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.doan.studyy.R;
import com.doan.studyy.databinding.S06CalendarEventItemBinding;
import com.doan.studyy.features.calendar.data.CalendarEvent;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Danh sách sự kiện của một ngày.
 *
 * <p>Mỗi dòng hiển thị tên và khoảng giờ; sự kiện lặp có thêm hậu tố "Lặp lại"
 * để người dùng biết đây là bản sao chứ không phải sự kiện riêng.
 */
public final class CalendarEventAdapter
        extends RecyclerView.Adapter<CalendarEventAdapter.EventHolder> {

    /** Callback khi người dùng bấm một sự kiện. */
    public interface OnEventClickListener {
        void onEventClick(@NonNull CalendarEvent event);
    }

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());

    private final List<CalendarEvent> events = new ArrayList<>();

    @Nullable
    private OnEventClickListener listener;

    public void submit(@Nullable List<CalendarEvent> newEvents) {
        events.clear();
        if (newEvents != null) {
            events.addAll(newEvents);
        }
        notifyDataSetChanged();
    }

    public void setOnEventClickListener(@Nullable OnEventClickListener listener) {
        this.listener = listener;
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    @NonNull
    @Override
    public EventHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        S06CalendarEventItemBinding binding = S06CalendarEventItemBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new EventHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull EventHolder holder, int position) {
        holder.bind(events.get(position));
    }

    final class EventHolder extends RecyclerView.ViewHolder {

        private final S06CalendarEventItemBinding binding;

        EventHolder(@NonNull S06CalendarEventItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull CalendarEvent event) {
            binding.tvCalendarEventTitle.setText(event.getTitle());
            binding.tvCalendarEventTime.setText(buildTimeText(event));
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onEventClick(event);
                }
            });
        }

        /** "09:00 - 10:30" (thêm "· Lặp lại" cho sự kiện lặp). */
        private String buildTimeText(@NonNull CalendarEvent event) {
            ZoneId zone = ZoneId.systemDefault();
            String start = TIME_FORMAT.format(
                    Instant.ofEpochMilli(event.getStartMillis()).atZone(zone));
            String end = TIME_FORMAT.format(
                    Instant.ofEpochMilli(event.getEndMillis()).atZone(zone));

            String time = binding.getRoot().getContext().getString(
                    R.string.tv_calendar_event_time_format, start, end);

            if (event.isRecurring()) {
                time = time + " " + binding.getRoot().getContext()
                        .getString(R.string.tv_calendar_event_repeats_suffix);
            }
            return time;
        }
    }
}