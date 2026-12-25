package com.doan.studyy.features.calendar.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.features.calendar.data.CalendarEvent;
import com.doan.studyy.features.calendar.data.CalendarRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.List;

/**
 * Trạng thái màn hình lịch chính: tháng đang xem, ngày đang chọn và sự kiện của
 * ngày đó.
 *
 * <p>ViewModel chỉ giữ dữ liệu đã tính sẵn (LiveData) để Fragment chỉ việc vẽ;
 * phép tính "sự kiện nào rơi vào ngày nào" nằm trong
 * {@link com.doan.studyy.features.calendar.data.CalendarRecurrence} và được
 * {@link CalendarRepository} gọi, nên ở đây không lặp lại logic đó.
 *
 * <p>Kế thừa {@link AndroidViewModel} để tự lấy {@code Application} làm
 * {@code Context} cho repository — không giữ tham chiếu Activity.
 */
public final class CalendarViewModel extends AndroidViewModel {

    private final CalendarRepository repository;

    private final MutableLiveData<YearMonth> month = new MutableLiveData<>();
    private final MutableLiveData<LocalDate> selectedDay = new MutableLiveData<>();
    private final MutableLiveData<List<CalendarEvent>> dayEvents = new MutableLiveData<>();
    private final MutableLiveData<List<LocalDate>> markedDays = new MutableLiveData<>();

    public CalendarViewModel(@NonNull Application application) {
        super(application);
        repository = CalendarRepository.get(application);

        YearMonth currentMonth = YearMonth.now();
        LocalDate today = LocalDate.now();

        month.setValue(currentMonth);
        selectedDay.setValue(today);
        refresh();
    }

    @NonNull
    public LiveData<YearMonth> getMonth() {
        return month;
    }

    @NonNull
    public LiveData<LocalDate> getSelectedDay() {
        return selectedDay;
    }

    @NonNull
    public LiveData<List<CalendarEvent>> getDayEvents() {
        return dayEvents;
    }

    @NonNull
    public LiveData<List<LocalDate>> getMarkedDays() {
        return markedDays;
    }

    /** Chọn một ngày trong lưới; đổi tháng nếu ngày đó khác tháng đang xem. */
    public void selectDay(@NonNull LocalDate day) {
        YearMonth target = YearMonth.from(day);
        if (!target.equals(month.getValue())) {
            month.setValue(target);
        }
        selectedDay.setValue(day);
        refresh();
    }

    /** Chuyển sang tháng trước, giữ ngày được chọn trong phạm vi tháng mới. */
    public void previousMonth() {
        shiftMonth(-1);
    }

    /** Chuyển sang tháng sau. */
    public void nextMonth() {
        shiftMonth(1);
    }

    private void shiftMonth(int delta) {
        YearMonth current = month.getValue();
        YearMonth target = (current == null ? YearMonth.now() : current).plusMonths(delta);
        month.setValue(target);

        // Ngày được chọn phải nằm trong tháng đang xem, nếu không danh sách sự
        // kiện sẽ nói về một ngày không còn trên lưới.
        LocalDate selected = selectedDay.getValue();
        int day = selected == null ? 1 : Math.min(selected.getDayOfMonth(), target.lengthOfMonth());
        selectedDay.setValue(target.atDay(day));

        refresh();
    }

    /** Đọc lại từ repository (sau khi tạo/sửa/xóa ở màn khác). */
    public void refresh() {
        LocalDate day = selectedDay.getValue();
        YearMonth currentMonth = month.getValue();

        if (day != null) {
            dayEvents.setValue(repository.getForDay(day));
        } else {
            dayEvents.setValue(Collections.<CalendarEvent>emptyList());
        }

        if (currentMonth != null) {
            markedDays.setValue(repository.getDaysWithEvents(
                    currentMonth.atDay(1),
                    currentMonth.atEndOfMonth()
            ));
        } else {
            markedDays.setValue(Collections.<LocalDate>emptyList());
        }
    }

    /** Ngày đang chọn, null nếu chưa khởi tạo (dùng trong Fragment). */
    @Nullable
    public LocalDate getSelectedDayValue() {
        return selectedDay.getValue();
    }
}