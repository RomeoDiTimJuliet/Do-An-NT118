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
 * ViewModel của màn "Tổng thời gian học".
 *
 * <h3>Số liệu từ đâu</h3>
 * <p>Trước đây sáu ô trong màn hình này là chuỗi mẫu ("02 giờ 05 phút",
 * "01 giờ 48 phút"...). Giờ mỗi ô đến từ {@code GET /study-sessions/statistics}
 * — server cộng các segment thật của người đang đăng nhập, cắt theo múi giờ
 * của họ, nên số khớp với thời gian họ đã học ngoài app.
 *
 * <h3>Vì sao dùng {@link LiveDataMap#map} chứ không set giá trị trong
 * {@code andThen}</h3>
 * <p>{@code ApiCall.andThen} chạy trên luồng mạng, còn {@code LiveData.setValue}
 * chỉ hợp lệ trên main thread — gọi sai sẽ ném {@code IllegalStateException},
 * và {@code ApiCall} cố tình nuốt exception của hook để một hook lỗi không biến
 * request thành công thành thất bại. Kết quả là số liệu không bao giờ được cập
 * nhật mà cũng không có lỗi nào hiện ra.
 *
 * <p>{@link LiveDataMap#map} chạy đúng trên main thread, nên vừa an toàn vừa
 * không phải tự post.
 *
 * <h3>Vì sao hiện {@code "--"} khi đang tải hoặc khi lỗi</h3>
 * <p>Giữ nguyên số cũ sẽ làm người dùng tưởng số đó là thật nhưng không đổi.
 * Đặt về {@code "--"} để màn hình không bao giờ hiện một con số sai.
 */
public class TotalTimeViewModel extends StatisticsViewModel {

    /** Giá trị hiện khi chưa có dữ liệu, đang tải, hoặc tải lỗi. */
    public static final String PLACEHOLDER = "--";

    private final TotalTimeRepository repository = new TotalTimeRepository();

    /** Trạng thái request gần nhất — Fragment observe để hiện lỗi. */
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
     * Tải số liệu thật. Gọi từ {@code onViewCreated}.
     *
     * <p>Dùng chung một request cho cả sáu ô: server đã trả đủ cả sáu con số
     * trong một response, gọi sáu lần riêng lẻ chỉ làm chậm màn hình mà không
     * có thêm thông tin.
     */
    public void load() {
        execute(repository.statistics(), state);
    }

    @NonNull
    public LiveData<Resource<StudyStatistics>> getState() {
        return state;
    }

    /** Lấy một ô số giây từ resource; {@code -1} nghĩa là chưa có dữ liệu thật. */
    private interface SecondsSelector {
        long select(@NonNull StudyStatistics stats);
    }

    /**
     * Định dạng một ô số giây.
     *
     * <p>Dùng {@link DurationFormat#shortDuration(long)} để cùng kiểu chữ với
     * màn hình học ngoài app — người dùng thấy "1 giờ 05 phút" ở cả hai nơi.
     * Riêng 0 giây thì trả {@code "--"}: chưa học gì khác hẳn với vừa học
     * dưới một phút.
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
