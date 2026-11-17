package com.doan.studyy.features.statistics.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.features.statistics.data.TotalTimeRepository;

/**
 * ViewModel cua man "Tong thoi gian hoc".
 *
 * <h3>So lieu tu dau</h3>
 * <p>Truoc day sau o trong man hinh nay la chuoi mau ("02 giờ 05 phút",
 * "01 giờ 48 phút"...). Gio moi o den tu {@code GET /study-sessions/statistics}
 * — server cong cac segment that cua nguoi dang dang nhap, cat theo mui gio
 * cua ho, nen so khop voi thoi gian ho da hoc ngoai app.
 *
 * <h3>Vi sao dung {@link LiveDataMap#map} chu khong set gia tri trong
 * {@code andThen}</h3>
 * <p>{@code ApiCall.andThen} chay tren luong mang, con {@code LiveData.setValue}
 * chi hop le tren main thread — goi sai se nem {@code IllegalStateException},
 * va {@code ApiCall} co tinh nuot exception cua hook de mot hook loi khong bien
 * request thanh cong thanh that bai. Ket qua la so lieu khong bao gio duoc cap
 * nhat ma cung khong co loi nao hien ra.
 *
 * <p>{@link LiveDataMap#map} chay dung tren main thread, nen vua an toan vua
 * khong phai tu post.
 *
 * <h3>Vi sao hien {@code "--"} khi dang tai hoac khi loi</h3>
 * <p>Giu nguyen so cu se lam nguoi dung tuong so do la that nhung khong doi.
 * Dat ve {@code "--"} de man hinh khong bao gio hien mot con so sai.
 */
public class TotalTimeViewModel extends StatisticsViewModel {

    /** Gia tri hien khi chua co du lieu, dang tai, hoac tai loi. */
    public static final String PLACEHOLDER = "--";

    private final TotalTimeRepository repository = new TotalTimeRepository();

    /** Trang thai request gan nhat — Fragment observe de hien loi. */
    private final MutableLiveData<Resource<StudyStatistics>> state =
            new MutableLiveData<>();

    private final LiveData<String> todayTotalTime =
            Transformations.map(state, r -> format(r, StudyStatistics::getTodayTotalSeconds));

    private final LiveData<String> dailyAverageTime =
            Transformations.map(state, r -> format(r, StudyStatistics::getDailyAverageSeconds));

    private final LiveData<String> flashcardTime =
            Transformations.map(state, r -> format(r, StudyStatistics::getTodayFlashcardSeconds));

    private final LiveData<String> testTime =
            Transformations.map(state, r -> format(r, StudyStatistics::getTodayTestSeconds));

    private final LiveData<String> groupTime =
            Transformations.map(state, r -> format(r, StudyStatistics::getTodayGroupStudySeconds));

    private final LiveData<String> outsideTime =
            Transformations.map(state, r -> format(r, StudyStatistics::getTodayOutsideStudySeconds));

    public TotalTimeViewModel() {
    }

    /**
     * Tai so lieu that. Goi tu {@code onViewCreated}.
     *
     * <p>Dung chung mot request cho ca sau o: server da tra du ca sau con so
     * trong mot response, goi sau lan rieng le chi lam cham man hinh ma khong
     * co them thong tin.
     */
    public void load() {
        execute(repository.statistics(), state);
    }

    @NonNull
    public LiveData<Resource<StudyStatistics>> getState() {
        return state;
    }

    /** Lay mot o so giay tu resource; {@code -1} nghia la chua co du lieu that. */
    private interface SecondsSelector {
        long select(@NonNull StudyStatistics stats);
    }

    /**
     * Dinh dang mot o so giay.
     *
     * <p>Dung {@link DurationFormat#shortDuration(long)} de cung kieu chu voi
     * man hinh hoc ngoai app — nguoi dung thay "1 giờ 05 phút" o ca hai noi.
     * Rieng 0 giay thi tra {@code "--"}: chua hoc gi khac han voi vua hoc
     * duoi mot phut.
     */
    @NonNull
    private static String format(
            @Nullable Resource<StudyStatistics> resource,
            @NonNull SecondsSelector selector
    ) {
        if (resource == null || !resource.isSuccess() || resource.getData() == null) {
            return PLACEHOLDER;
        }
        return format(selector.select(resource.getData()));
    }

    @NonNull
    public static String format(long seconds) {
        if (seconds <= 0L) {
            return PLACEHOLDER;
        }
        return DurationFormat.shortDuration(seconds);
    }

    // Returns today total study time LiveData
    @NonNull
    public LiveData<String> getTodayTotalTime() {
        return todayTotalTime;
    }

    // Returns daily average study time LiveData
    @NonNull
    public LiveData<String> getDailyAverageTime() {
        return dailyAverageTime;
    }

    // Returns flashcard usage time LiveData
    @NonNull
    public LiveData<String> getFlashcardTime() {
        return flashcardTime;
    }

    // Returns test practice time LiveData
    @NonNull
    public LiveData<String> getTestTime() {
        return testTime;
    }

    // Returns group study time LiveData
    @NonNull
    public LiveData<String> getGroupTime() {
        return groupTime;
    }

    // Returns outside self-study time LiveData
    @NonNull
    public LiveData<String> getOutsideTime() {
        return outsideTime;
    }
}
