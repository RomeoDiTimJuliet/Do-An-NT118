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
 * Trang thai man hinh lich chinh: thang dang xem, ngay dang chon va su kien cua
 * ngay do.
 *
 * <p>ViewModel chi giu du lieu da tinh san (LiveData) de Fragment chi viec ve;
 * phep tinh "su kien nao roi vao ngay nao" nam trong
 * {@link com.doan.studyy.features.calendar.data.CalendarRecurrence} va duoc
 * {@link CalendarRepository} goi, nen o day khong lap lai logic do.
 *
 * <p>Ke thua {@link AndroidViewModel} de tu lay {@code Application} lam
 * {@code Context} cho repository — khong giu tham chieu Activity.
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

    /** Chon mot ngay trong luoi; doi thang neu ngay do khac thang dang xem. */
    public void selectDay(@NonNull LocalDate day) {
        YearMonth target = YearMonth.from(day);
        if (!target.equals(month.getValue())) {
            month.setValue(target);
        }
        selectedDay.setValue(day);
        refresh();
    }

    /** Chuyen sang thang truoc, giu ngay duoc chon trong pham vi thang moi. */
    public void previousMonth() {
        shiftMonth(-1);
    }

    /** Chuyen sang thang sau. */
    public void nextMonth() {
        shiftMonth(1);
    }

    private void shiftMonth(int delta) {
        YearMonth current = month.getValue();
        YearMonth target = (current == null ? YearMonth.now() : current).plusMonths(delta);
        month.setValue(target);

        // Ngay duoc chon phai nam trong thang dang xem, neu khong danh sach su
        // kien se noi ve mot ngay khong con tren luoi.
        LocalDate selected = selectedDay.getValue();
        int day = selected == null ? 1 : Math.min(selected.getDayOfMonth(), target.lengthOfMonth());
        selectedDay.setValue(target.atDay(day));

        refresh();
    }

    /** Doc lai tu repository (sau khi tao/sua/xoa o man khac). */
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

    /** Ngay dang chon, null neu chua khoi tao (dung trong Fragment). */
    @Nullable
    public LocalDate getSelectedDayValue() {
        return selectedDay.getValue();
    }
}