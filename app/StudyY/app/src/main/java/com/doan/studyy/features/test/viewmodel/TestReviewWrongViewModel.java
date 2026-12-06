package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.features.test.data.TestReviewWrongRepository;
import com.doan.studyy.features.test.data.model.ReviewWrong;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** ViewModel cho màn xem lại các câu sai và chuẩn bị lượt làm lại câu sai. */
public class TestReviewWrongViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private static final ExecutorService NETWORK_EXECUTOR = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "studyy-test-review-wrong");
        thread.setDaemon(true);
        return thread;
    });

    private final TestReviewWrongRepository repository;

    // danh sách các câu hỏi trả lời sai cần ôn lại
    private final MutableLiveData<List<ReviewWrong>> wrongQuestions = new MutableLiveData<>();
    private final MutableLiveData<Boolean> retryReadyEvent = new MutableLiveData<>(false);
    private final MutableLiveData<String> actionError = new MutableLiveData<>();

    private long testId;
    private long attemptId;
    private volatile boolean cleared;

    public TestReviewWrongViewModel(@NonNull Application application) {
        super(application);
        repository = new TestReviewWrongRepository(application);
    }

    @Override
    protected void onCleared() {
        cleared = true;
        super.onCleared();
    }


    // ==================== QUẢN LÝ DANH SÁCH CÂU SAI ====================

    public LiveData<List<ReviewWrong>> getWrongQuestions() {
        return wrongQuestions;
    }

    public void setWrongQuestions(List<ReviewWrong> items) {
        wrongQuestions.setValue(items);
    }

    @NonNull
    public LiveData<Boolean> getRetryReadyEvent() {
        return retryReadyEvent;
    }

    @NonNull
    public LiveData<String> getActionError() {
        return actionError;
    }

    public void clearRetryReadyEvent() {
        retryReadyEvent.setValue(false);
    }

    public void clearActionError() {
        actionError.setValue(null);
    }


    // ==================== LẤY & LƯU DỮ LIỆU (ROOMDB & SERVER) ====================

    public void loadWrongQuestions() {
        loadWrongQuestions(testId, attemptId);
    }

    public void loadWrongQuestions(long testId, long attemptId) {
        this.testId = testId;
        this.attemptId = attemptId;

        repository.loadLocalWrongQuestions(testId, attemptId, local -> {
            if (!cleared && local != null && (wrongQuestions.getValue() == null || attemptId <= 0L)) {
                wrongQuestions.setValue(local);
            }
        });

        if (attemptId > 0L) {
            NETWORK_EXECUTOR.execute(() -> {
                try {
                    List<ReviewWrong> remoteItems = repository.fetchWrongQuestionsFromServer(attemptId);
                    if (!cleared) {
                        wrongQuestions.postValue(remoteItems);
                    }
                } catch (ApiException e) {
                    if (!cleared) {
                        actionError.postValue(e.getUserMessage());
                    }
                } catch (RuntimeException e) {
                    if (!cleared) {
                        actionError.postValue("Không tải được danh sách câu sai.");
                    }
                }
            });
        }
    }

    public void prepareRetryWrongQuestions() {
        prepareRetryWrongQuestions(testId);
    }

    public void prepareRetryWrongQuestions(long testId) {
        long targetTestId = testId > 0L ? testId : this.testId;
        List<ReviewWrong> current = wrongQuestions.getValue();
        List<ReviewWrong> items = current != null ? new ArrayList<>(current) : new ArrayList<>();
        if (targetTestId <= 0L || items.isEmpty()) {
            actionError.setValue("Không có câu sai để làm lại.");
            return;
        }
        repository.prepareRetryWrongQuestions(targetTestId, items, () -> {
            if (!cleared) {
                retryReadyEvent.setValue(true);
            }
        });
    }
}
