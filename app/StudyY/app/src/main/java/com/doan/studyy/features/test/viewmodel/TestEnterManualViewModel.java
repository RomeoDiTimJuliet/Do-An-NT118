package com.doan.studyy.features.test.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.doan.studyy.core.network.Resource;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.features.test.data.TestEnterManualRepository;
import com.doan.studyy.features.test.data.model.TestEnterManual;

import java.util.ArrayList;
import java.util.List;

/**
 * ViewModel màn "Soạn câu hỏi thủ công".
 * Luôn giữ câu hỏi ở trạng thái DRAFT, không bao giờ tự động xuất bản.
 */
public class TestEnterManualViewModel extends TestViewModel {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    private final TestEnterManualRepository repository;

    // trạng thái kết quả gửi/lưu danh sách câu hỏi nháp
    private final MutableLiveData<Boolean> isSubmissionSuccessful = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> savingState = new MutableLiveData<>(false);
    private final MutableLiveData<Resource<List<OwnerQuestionRemote>>> bulkSaveState = new MutableLiveData<>();
    private volatile boolean submitting = false;

    public TestEnterManualViewModel(@NonNull Application application) {
        super(application);
        repository = new TestEnterManualRepository(application);
    }


    // ==================== QUẢN LÝ TRẠNG THÁI NHẬP CÂU HỎI ====================

    @NonNull
    public LiveData<Boolean> getIsSubmissionSuccessful() {
        return isSubmissionSuccessful;
    }

    @NonNull
    public LiveData<Boolean> getSavingState() {
        return savingState;
    }

    @NonNull
    public LiveData<Resource<List<OwnerQuestionRemote>>> getBulkSaveState() {
        return bulkSaveState;
    }

    public void resetSubmissionFlag() {
        isSubmissionSuccessful.setValue(false);
    }


    // ==================== LƯU & GỬI DỮ LIỆU (ROOMDB & SERVER) ====================

    public void submitQuestions(@Nullable List<TestEnterManual> questions) {
        submitQuestions(0L, questions);
    }

    /**
     * Làm sạch dữ liệu và lưu câu hỏi ở trạng thái DRAFT:
     * - Nếu testId > 0: gọi POST /tests/{testId}/questions/bulk và đồng bộ RoomDB.
     * - Nếu testId <= 0: nối thêm vào bản nháp cục bộ (LOCAL_DRAFT_EID) trong RoomDB.
     */
    public void submitQuestions(long testId, @Nullable List<TestEnterManual> questions) {
        if (submitting || Boolean.TRUE.equals(savingState.getValue())
                || questions == null || questions.isEmpty()) {
            return;
        }
        submitting = true;
        savingState.setValue(true);

        List<TestEnterManual> cleaned = new ArrayList<>(questions.size());
        for (TestEnterManual q : questions) {
            if (q == null) {
                continue;
            }
            q.setQuestionTitle(safeTrim(q.getQuestionTitle()));
            q.setChoiceA(safeTrim(q.getChoiceA()));
            q.setChoiceB(safeTrim(q.getChoiceB()));
            q.setChoiceC(safeTrim(q.getChoiceC()));
            q.setChoiceD(safeTrim(q.getChoiceD()));
            q.setCorrectAnswer(safeTrim(q.getCorrectAnswer()));
            cleaned.add(q);
        }

        if (testId > 0L) {
            execute(
                    repository.addQuestionsBulkDraft(testId, cleaned)
                            .andThen(ignored -> isSubmissionSuccessful.postValue(true))
                            .andThenAlways(() -> {
                                submitting = false;
                                savingState.postValue(false);
                            }),
                    bulkSaveState
            );
        } else {
            repository.stageLocalDraftQuestions(cleaned, true, count -> {
                submitting = false;
                savingState.setValue(false);
                isSubmissionSuccessful.setValue(true);
            });
        }
    }

    @NonNull
    private static String safeTrim(@Nullable String text) {
        return text == null ? "" : text.trim();
    }
}
