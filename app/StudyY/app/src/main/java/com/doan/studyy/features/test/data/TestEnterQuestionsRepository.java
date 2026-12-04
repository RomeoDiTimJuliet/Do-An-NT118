package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.TestEnterManual;
import com.doan.studyy.features.test.data.model.TestNavArgs;

import java.util.List;
import java.util.function.Consumer;

/**
 * Nguồn dữ liệu màn "Nhập câu hỏi" (từ tệp hoặc điều hướng soạn thủ công).
 * Giữ toàn bộ dữ liệu câu hỏi ở trạng thái DRAFT.
 */
public class TestEnterQuestionsRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    private final TestEnterManualRepository manualDelegate;

    public TestEnterQuestionsRepository() {
        super();
        this.manualDelegate = new TestEnterManualRepository();
    }

    public TestEnterQuestionsRepository(@NonNull Application application) {
        super(application);
        this.manualDelegate = new TestEnterManualRepository(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    /**
     * Đọc số lượng câu hỏi đang được lưu nháp trong RoomDB (LOCAL_DRAFT_EID hoặc testId).
     */
    public void loadStagedQuestionCount(long testId, @NonNull Consumer<Integer> callback) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(0));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            long targetEid = testId > 0L ? testId : TestNavArgs.LOCAL_DRAFT_EID;
            StudyYDb.ExamInformation exam = testDao.getExam(targetEid);
            int count = 0;
            if (exam != null) {
                List<Question> parsed = deserializeQuestions(exam.questions);
                count = Math.max(exam.questionNum, parsed.size());
            }
            final int result = count;
            MAIN_HANDLER.post(() -> callback.accept(result));
        });
    }

    /**
     * Nối thêm danh sách câu hỏi đã parse từ tệp vào bản nháp cục bộ (LOCAL_DRAFT_EID).
     */
    public void stageLocalDraftQuestions(
            @NonNull List<TestEnterManual> items,
            boolean append,
            @NonNull Consumer<Integer> callback
    ) {
        manualDelegate.stageLocalDraftQuestions(items, append, callback);
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    /**
     * Gửi danh sách câu hỏi đã import lên đề DRAFT trên server (POST /tests/{id}/questions/bulk).
     */
    @NonNull
    public ApiCall<List<OwnerQuestionRemote>> addQuestionsBulkDraft(
            long testId,
            @NonNull List<TestEnterManual> items
    ) {
        return manualDelegate.addQuestionsBulkDraft(testId, items);
    }
}
