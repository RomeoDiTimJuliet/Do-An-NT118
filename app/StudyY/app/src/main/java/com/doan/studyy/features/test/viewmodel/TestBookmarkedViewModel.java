package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.features.test.data.TestBookmarkedRepository;
import com.doan.studyy.features.test.data.model.TestBookmark;

import java.util.List;

/** ViewModel cho màn danh sách câu hỏi đã đánh dấu (chỉ lưu trữ cục bộ trong RoomDB). */
public class TestBookmarkedViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    public static final class OpenQuestionEvent {
        public final int index;
        public final boolean readOnly;
        public final long attemptId;
        public final boolean retryWrong;

        public OpenQuestionEvent(int index, boolean readOnly, long attemptId, boolean retryWrong) {
            this.index = index;
            this.readOnly = readOnly;
            this.attemptId = attemptId;
            this.retryWrong = retryWrong;
        }
    }

    private final TestBookmarkedRepository repository;

    // số lượng câu hỏi đã đánh dấu
    private final MutableLiveData<Integer> bookmarkedCount = new MutableLiveData<>(0);
    // danh sách câu hỏi đã đánh dấu
    private final MutableLiveData<List<TestBookmark>> bookmarkedList = new MutableLiveData<>();
    private final MutableLiveData<OpenQuestionEvent> openQuestionEvent = new MutableLiveData<>();

    private long testId;
    private long attemptId;

    public TestBookmarkedViewModel(@NonNull Application application) {
        super(application);
        repository = new TestBookmarkedRepository(application);
    }


    // ==================== QUẢN LÝ CÂU HỎI ĐÁNH DẤU ====================

    public LiveData<Integer> getBookmarkedCount() {
        return bookmarkedCount;
    }

    public LiveData<List<TestBookmark>> getBookmarkedList() {
        return bookmarkedList;
    }

    @NonNull
    public LiveData<OpenQuestionEvent> getOpenQuestionEvent() {
        return openQuestionEvent;
    }

    public void clearOpenQuestionEvent() {
        openQuestionEvent.setValue(null);
    }

    public void setBookmarkedData(int count, List<TestBookmark> list) {
        bookmarkedCount.setValue(count);
        bookmarkedList.setValue(list);
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB) ====================

    public void loadBookmarkedData() {
        loadBookmarkedData(testId, attemptId);
    }

    public void loadBookmarkedData(long testId, long attemptId) {
        this.testId = testId;
        this.attemptId = attemptId;
        repository.loadBookmarkedQuestions(testId, attemptId, data ->
                setBookmarkedData(data.items.size(), data.items)
        );
    }

    public void selectBookmarkedQuestion(int index) {
        selectBookmarkedQuestion(testId, attemptId, index);
    }

    public void selectBookmarkedQuestion(long testId, long attemptId, int index) {
        long targetTestId = testId > 0L ? testId : this.testId;
        long targetAttemptId = attemptId > 0L ? attemptId : this.attemptId;
        repository.selectBookmarkedQuestion(targetTestId, targetAttemptId, index, data ->
                openQuestionEvent.setValue(new OpenQuestionEvent(
                        index,
                        data.readOnly,
                        data.attemptId,
                        data.retryWrong
                ))
        );
    }
}
