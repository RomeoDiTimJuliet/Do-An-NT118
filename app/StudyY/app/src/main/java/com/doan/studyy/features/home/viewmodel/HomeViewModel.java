package com.doan.studyy.features.home.viewmodel;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.doan.studyy.core.base.BaseViewModel;
import com.doan.studyy.core.network.Resource;
import com.doan.studyy.core.utils.DurationFormat;
import com.doan.studyy.core.utils.GoalLabels;
import com.doan.studyy.data.model.StudyActivityType;
import com.doan.studyy.data.model.StudyGoal;
import com.doan.studyy.data.model.StudyStatistics;
import com.doan.studyy.data.model.User;
import com.doan.studyy.features.calendar.data.CalendarEvent;
import com.doan.studyy.features.calendar.data.CalendarRepository;
import com.doan.studyy.features.home.data.HomeRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * ViewModel của màn Trang chủ.
 *
 * <p>Hai nguồn dữ liệu khác nhau:
 * <ul>
 *   <li><b>Tên và avatar</b> — từ {@code GET /auth/me}, tức là dữ liệu thật của
 *       tài khoản đang đăng nhập.</li>
 *   <li><b>Sự kiện sắp diễn ra</b> — từ {@link CalendarRepository} (lưu trên
 *       máy). Trước đây ô này là một card trắng rỗng vì chưa ai đọc lịch; giờ
 *       lịch đã lưu thật nên hiện được sự kiện gần nhất.</li>
 * </ul>
 *
 * <p>Số giờ học (timer, mục tiêu, trung bình) vẫn là mẫu: module thống kê chưa
 * có API, và lấy lịch thay vào sẽ sai — lịch là <i>kế hoạch</i>, không phải
 * <i>thời gian đã học thật</i>.
 */
public class HomeViewModel extends BaseViewModel {

    /** Số ngày tối đa nhìn tới khi tìm sự kiện sắp diễn ra. */
    private static final int UPCOMING_LOOKAHEAD_DAYS = 30;

    private static final DateTimeFormatter HH_MM =
            DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault());

    private final HomeRepository repository = new HomeRepository();

    /**
     * Số liệu thời gian học thật từ {@code GET /study-sessions/statistics}.
     *
     * <p>Trước đây ba ô này là hằng số (47916 giây, "01 giờ 48 phút") nên đồng
     * hồ đứng yên dù người dùng vừa học xong một phiên. Giờ lấy từ server —
     * cùng nguồn với màn "Tổng thời gian học", nên hai màn không bao giờ lệch.
     *
     * <p>Dùng {@link LiveDataMap#map} thay vì set giá trị trong
     * {@code andThen}: hook đó chạy trên luồng mạng, mà {@code setValue} chỉ
     * hợp lệ trên main thread. Gọi sai sẽ ném {@code IllegalStateException}
     * và {@code ApiCall} nuốt mất exception đó — số liệu im lặng không cập nhật.
     */
    private final MutableLiveData<Resource<StudyStatistics>> statisticsState =
            new MutableLiveData<>();

    private final LiveData<String> todayTimer =
            Transformations.map(statisticsState, r -> {
                StudyStatistics stats = dataOf(r);
                return stats == null
                        ? DurationFormat.clock(0L)
                        : DurationFormat.clock(stats.getTodayTotalSeconds());
            });

    /** Mục tiêu hôm nay từ {@code GET /study-goals}; null khi chưa tải xong / lỗi. */
    private final MutableLiveData<Resource<List<StudyGoal>>> goalsState =
            new MutableLiveData<>();

    /** "Mục tiêu: 2 giờ / ngày" khi đã đặt mục tiêu thời gian tự học, ngược lại null (ẩn). */
    private final LiveData<String> todayGoal =
            Transformations.map(goalsState, r -> {
                List<StudyGoal> goals = goalsOf(r);
                if (goals != null) {
                    for (StudyGoal goal : goals) {
                        if (goal.getGoalType() == StudyActivityType.OUTSIDE_STUDY
                                && goal.getTargetSeconds() > 0L) {
                            return "Mục tiêu: " + GoalLabels.targetTime(goal.getTargetSeconds())
                                    + " / ngày";
                        }
                    }
                }
                return null;
            });

    /** Các mục tiêu khác (flashcard, luyện đề, ...) hiện dưới "Tiện ích học tập". */
    private final LiveData<List<StudyGoal>> otherGoals =
            Transformations.map(goalsState, r -> {
                List<StudyGoal> result = new java.util.ArrayList<>();
                List<StudyGoal> goals = goalsOf(r);
                if (goals != null) {
                    for (StudyGoal goal : goals) {
                        if (goal.getGoalType() != StudyActivityType.OUTSIDE_STUDY) {
                            result.add(goal);
                        }
                    }
                }
                return result;
            });

    private final LiveData<String> averageTimer =
            Transformations.map(statisticsState, r -> {
                StudyStatistics stats = dataOf(r);
                return stats == null ? NO_DATA : formatAverage(stats.getDailyAverageSeconds());
            });

    /** Chữ hiện khi chưa có dữ liệu (người dùng mới, chưa học gì). */
    private static final String NO_DATA = "--";

    private final MutableLiveData<String> subtitle = new MutableLiveData<>("");
    private final MutableLiveData<String> avatar = new MutableLiveData<>("");

    /** Tiêu đề sự kiện sắp diễn ra; null khi không có sự kiện nào. */
    private final MutableLiveData<String> upcomingTitle = new MutableLiveData<>();

    /** Dòng thời gian của sự kiện sắp diễn ra, ví dụ {@code "Hôm nay · 09:00"}. */
    private final MutableLiveData<String> upcomingTime = new MutableLiveData<>();

    public HomeViewModel() {
        super();
        // Không tải số liệu ở đây: HomeFragment gọi loadStatistics() trong
        // onResume, nhờ vậy mỗi lần quay lại Trang chủ (kể cả sau khi kết thúc
        // một phiên học ngoài app) đồng hồ đều được cập nhật.
    }

    public void fetchUser() {
        execute(repository.getMe(), new MutableLiveData<Resource<User>>() {
            @Override
            public void setValue(Resource<User> value) {
                super.setValue(value);
                if (value != null && value.isSuccess() && value.getData() != null) {
                    User user = value.getData();
                    subtitle.setValue(greeting() + ", " + user.getFirstName() + "!");
                    avatar.setValue(user.getInitials());
                }
            }
        });
    }

    @NonNull
    private static String greeting() {
        return greetingForHour(LocalTime.now().getHour());
    }

    /** Quy tắc chào theo giờ địa phương, tách riêng để kiểm thử ranh giới. */
    @NonNull
    public static String greetingForHour(int hour) {
        if (hour < 0 || hour > 23) {
            throw new IllegalArgumentException("hour must be 0..23");
        }
        if (hour < 3) {
            return "Cú đêm nhỉ!";
        }
        if (hour < 12) {
            return "Chào buổi sáng";
        }
        if (hour < 18) {
            return "Chào buổi chiều";
        }
        return "Chào buổi tối";
    }

    /**
     * Tải số liệu thời gian học thật cho đồng hồ hôm nay và trung bình ngày.
     *
     * <p>Lấy từ server thay vì tự tính: app không có endpoint liệt kê phiên, và
     * một phiên bắt đầu 23:50 phải chia cho hai ngày theo múi giờ người dùng
     * — chỉ server làm đúng được việc đó.
     *
     * <p>Lỗi mạng ở đây không hiện Toast: màn Trang chủ vẫn dùng được (lịch,
     * tên, avatar), và ba ô số chỉ là thông tin phụ. Hiện Toast mỗi lần mở app
     * khi mất mạng sẽ phiền hơn là giúp.
     */
    public void loadStatistics() {
        execute(repository.statistics(), statisticsState);
    }

    /** Tải mục tiêu của hôm nay (gọi ở onResume để thấy đổi từ màn Mục tiêu). */
    public void loadGoals() {
        execute(repository.goalsOf(LocalDate.now().toString(), ZoneId.systemDefault().getId()), goalsState);
    }

    @Nullable
    private static List<StudyGoal> goalsOf(@Nullable Resource<List<StudyGoal>> resource) {
        if (resource == null || !resource.isSuccess()) {
            return null;
        }
        return resource.getData();
    }

    /** Dữ liệu thật trong resource, hoặc null khi chưa tải xong / tải lỗi. */
    @Nullable
    private static StudyStatistics dataOf(@Nullable Resource<StudyStatistics> resource) {
        if (resource == null || !resource.isSuccess()) {
            return null;
        }
        return resource.getData();
    }

    /**
     * Trung bình mỗi ngày: giữ nguyên {@code "--"} khi chưa học gì.
     *
     * <p>{@link DurationFormat#shortDuration(long)} trả "duới 1 phút" cho 0
     * giây, nhưng ô này là trung bình cả tháng — người dùng mới chưa học gì mà
     * thấy "duới 1 phút" sẽ tưởng mình đã học.
     */
    @NonNull
    private static String formatAverage(long seconds) {
        if (seconds <= 0L) {
            return NO_DATA;
        }
        return DurationFormat.shortDuration(seconds);
    }

    /**
     * Tìm sự kiện gần nhất từ hôm nay trở đi và đẩy lên giao diện.
     *
     * <p>Duyệt theo từng ngày thay vì lấy hết sự kiện rồi tự so sánh: sự kiện
     * lặp chỉ "xuất hiện" ở một ngày cụ thể qua
     * {@link CalendarRepository#getForDay(LocalDate)}, nên phải hỏi repository
     * theo ngày mới đúng.
     *
     * <p>Với hôm nay, bỏ qua sự kiện đã kết thúc — "sắp diễn ra" mà hiện một
     * buổi học đã xong từ sáng thì vô nghĩa.
     *
     * <p>Nhận {@code Context} ở đây thay vì giữ trong ViewModel: {@code
     * CalendarRepository} là singleton theo application context, nên cách này
     * không giữ Activity nào bị huỷ.
     */
    public void loadUpcoming(@NonNull Context context) {

        CalendarRepository calendar = CalendarRepository.get(context);

        LocalDate today = LocalDate.now();
        long now = System.currentTimeMillis();

        for (int offset = 0; offset <= UPCOMING_LOOKAHEAD_DAYS; offset++) {

            LocalDate day = today.plusDays(offset);
            List<CalendarEvent> events = calendar.getForDay(day);

            for (CalendarEvent event : events) {

                if (offset == 0 && event.getEndMillis() <= now) {
                    continue;
                }

                upcomingTitle.setValue(event.getTitle());
                upcomingTime.setValue(formatUpcoming(day, event.getStartMillis(), today));
                return;
            }
        }

        // Không có sự kiện nào trong 30 ngày tới: để null cho Fragment ẩn card.
        upcomingTitle.setValue(null);
        upcomingTime.setValue(null);
    }

    /**
     * Nhãn thời gian của sự kiện sắp diễn ra.
     *
     * <p>Ngày gần thì nói "Hôm nay" / "Ngày mai" — dễ đọc hơn một mốc ngày đầy
     * đủ; xa hơn thì ghi ngày tháng.
     */
    @NonNull
    private static String formatUpcoming(
            @NonNull LocalDate day,
            long startMillis,
            @NonNull LocalDate today
    ) {

        String time = LocalTime.ofInstant(
                Instant.ofEpochMilli(startMillis),
                ZoneId.systemDefault()
        ).format(HH_MM);

        if (day.isEqual(today)) {
            return "Hôm nay · " + time;
        }

        if (day.isEqual(today.plusDays(1))) {
            return "Ngày mai · " + time;
        }

        return day.format(DateTimeFormatter.ofPattern("d/M", Locale.getDefault()))
                + " · " + time;
    }

    // Returns today study timer LiveData
    public LiveData<String> getTodayTimer() {
        return todayTimer;
    }

    // Returns today study goal LiveData
    public LiveData<String> getTodayGoal() {
        return todayGoal;
    }

    public LiveData<List<StudyGoal>> getOtherGoals() {
        return otherGoals;
    }

    // Returns average study timer LiveData
    public LiveData<String> getAverageTimer() {
        return averageTimer;
    }

    // Returns greeting subtitle LiveData
    public LiveData<String> getSubtitle() {
        return subtitle;
    }

    // Returns user avatar initials LiveData
    public LiveData<String> getAvatar() {
        return avatar;
    }

    /** Tiêu đề sự kiện sắp diễn ra; null khi không có. */
    @NonNull
    public LiveData<String> getUpcomingTitle() {
        return upcomingTitle;
    }

    /** Dòng thời gian của sự kiện sắp diễn ra; null khi không có. */
    @NonNull
    public LiveData<String> getUpcomingTime() {
        return upcomingTime;
    }
}
