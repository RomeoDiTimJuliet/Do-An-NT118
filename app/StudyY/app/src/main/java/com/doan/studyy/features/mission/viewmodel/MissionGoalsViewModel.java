package com.doan.studyy.features.mission.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.network.body.StudyGoalBody;
import com.doan.studyy.core.network.body.UpdateStudyGoalBody;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.data.model.StudyGoalWeekDay;
import com.doan.studyy.features.mission.data.MissionGoalsRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Trang thai man "Muc tieu hoc tap": ngay dang chon, chu ky (ngay/tuan),
 * danh sach muc tieu cua ngay do va tom tat tuan.
 */
public class MissionGoalsViewModel extends MissionViewModel {

    private final MissionGoalsRepository repository = new MissionGoalsRepository();

    private final MutableLiveData<LocalDate> selectedDate =
            new MutableLiveData<>(LocalDate.now());
    private final MutableLiveData<Boolean> weekly = new MutableLiveData<>(false);
    private final MutableLiveData<Resource<List<StudyGoal>>> goals = new MutableLiveData<>();
    private final MutableLiveData<Resource<List<StudyGoalWeekDay>>> week = new MutableLiveData<>();
    private final MutableLiveData<Resource<StudyGoal>> saveState = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> deleteState = new MutableLiveData<>();

    public MissionGoalsViewModel() {
        super();
    }

    @NonNull
    private static String zone() {
        return ZoneId.systemDefault().getId();
    }

    /** Thu hai cua tuan chua {@code day}. */
    @NonNull
    public static LocalDate mondayOf(@NonNull LocalDate day) {
        return day.with(DayOfWeek.MONDAY);
    }

    @NonNull
    public LiveData<LocalDate> getSelectedDate() {
        return selectedDate;
    }

    @NonNull
    public LiveData<Boolean> getWeekly() {
        return weekly;
    }

    @NonNull
    public LiveData<Resource<List<StudyGoal>>> getGoals() {
        return goals;
    }

    @NonNull
    public LiveData<Resource<List<StudyGoalWeekDay>>> getWeek() {
        return week;
    }

    @NonNull
    public LiveData<Resource<StudyGoal>> getSaveState() {
        return saveState;
    }

    @NonNull
    public LiveData<Resource<Void>> getDeleteState() {
        return deleteState;
    }

    /** Chon ngay; khong cho chon ngay da qua (spec: khong dat muc tieu cho qua khu). */
    public void selectDate(@NonNull LocalDate day) {
        if (day.isBefore(LocalDate.now())) {
            return;
        }
        selectedDate.setValue(day);
        loadGoals();
    }

    public void setWeekly(boolean value) {
        weekly.setValue(value);
    }

    public void load() {
        loadGoals();
        loadWeek();
    }

    public void loadGoals() {
        LocalDate day = selectedDate.getValue();
        if (day == null) {
            return;
        }
        execute(repository.goalsOf(day.toString(), zone()), goals);
    }

    public void loadWeek() {
        LocalDate day = selectedDate.getValue();
        if (day == null) {
            return;
        }
        execute(repository.week(mondayOf(day).toString(), zone()), week);
    }

    /** Tao muc tieu cho ngay dang chon (hoac lap theo thu neu dang o che do tuan). */
    public void create(
            @NonNull StudyActivityType type,
            long targetSeconds,
            int targetCount,
            boolean repeatInDay
    ) {
        LocalDate day = selectedDate.getValue();
        if (day == null) {
            return;
        }
        StudyGoalBody body = Boolean.TRUE.equals(weekly.getValue())
                ? StudyGoalBody.weekly(
                        day.getDayOfWeek().getValue(), type, targetSeconds, targetCount, repeatInDay)
                : StudyGoalBody.daily(
                        day.toString(), type, targetSeconds, targetCount, repeatInDay);
        execute(repository.create(body, zone()), saveState);
    }

    public void update(long id, long targetSeconds, int targetCount, boolean repeatInDay) {
        execute(
                repository.update(
                        id,
                        new UpdateStudyGoalBody(targetSeconds, targetCount, repeatInDay),
                        zone()),
                saveState
        );
    }

    public void delete(long id) {
        execute(repository.delete(id), deleteState);
    }
}
