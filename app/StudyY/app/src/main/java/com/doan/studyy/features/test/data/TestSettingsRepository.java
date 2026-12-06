package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.GsonFactory;
import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.core.network.body.CreateTestBody;
import com.doan.studyy.core.network.body.UpdateTestBody;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.data.model.TestSetting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Nguồn dữ liệu màn "Cài đặt đề" (Bước 2/2).
 * Chỉ tạo/cập nhật bài kiểm tra ở trạng thái DRAFT và đẩy câu hỏi nháp lên server,
 * không tự động xuất bản (publishTest).
 */
public class TestSettingsRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    public TestSettingsRepository() {
        super();
    }

    public TestSettingsRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    /**
     * Đọc số lượng câu hỏi nháp hiện có (từ testId trên máy hoặc LOCAL_DRAFT_EID).
     */
    public void loadStagedQuestionCount(long testId, @NonNull Consumer<Integer> callback) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(0));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            int total = 0;
            if (testId > 0L) {
                StudyYDb.ExamInformation existing = testDao.getExam(testId);
                if (existing != null) {
                    total += Math.max(existing.questionNum, deserializeQuestions(existing.questions).size());
                }
            }
            StudyYDb.ExamInformation localDraft = testDao.getExam(TestNavArgs.LOCAL_DRAFT_EID);
            if (localDraft != null) {
                total += Math.max(localDraft.questionNum, deserializeQuestions(localDraft.questions).size());
            }
            final int count = total;
            MAIN_HANDLER.post(() -> callback.accept(count));
        });
    }

    /**
     * Nạp thông tin cấu hình đã cache của bài kiểm tra khi người dùng quay lại từ bước sau.
     */
    public void loadCachedSetting(long testId, @NonNull Consumer<TestSetting> callback) {
        if (testDao == null || testId <= 0L) {
            MAIN_HANDLER.post(() -> callback.accept(null));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            TestSetting mapped = null;
            if (exam != null) {
                int minutes = durationSecondsToMinutes((int) exam.givenTime);
                mapped = new TestSetting(
                        exam.eid,
                        exam.givenTitle != null ? exam.givenTitle : "",
                        minutes > 0 ? String.valueOf(minutes) : "",
                        exam.desc != null ? exam.desc : "",
                        false,
                        false,
                        false
                );
            }
            final TestSetting result = mapped;
            MAIN_HANDLER.post(() -> callback.accept(result));
        });
    }

    /**
     * Đọc danh sách câu hỏi đang chờ ở LOCAL_DRAFT_EID và đóng gói thành BulkQuestionsBody (chạy trên luồng nền).
     */
    @Nullable
    public BulkQuestionsBody loadLocalDraftBulkBodySync() {
        if (testDao == null) {
            return null;
        }
        StudyYDb.ExamInformation draft = testDao.getExam(TestNavArgs.LOCAL_DRAFT_EID);
        if (draft == null) {
            return null;
        }
        List<Question> questions = deserializeQuestions(draft.questions);
        if (questions.isEmpty()) {
            return null;
        }
        BulkQuestionsBody body = new BulkQuestionsBody();
        for (Question q : questions) {
            if (q == null || q.getContent() == null || q.getContent().trim().isEmpty()) {
                continue;
            }
            List<String> options = new ArrayList<>(4);
            for (int i = 0; i < 4; i++) {
                String text = q.getOptionText(i);
                if (text != null && !text.trim().isEmpty()) {
                    options.add(text.trim());
                }
            }
            int correctIdx = q.getCorrectOption();
            if (options.size() >= 2 && correctIdx >= 0 && correctIdx < options.size()) {
                body.add(q.getContent().trim(), options, correctIdx);
            }
        }
        return body.isEmpty() ? null : body;
    }

    public void clearLocalDraftSync() {
        if (testDao != null) {
            testDao.deleteExamById(TestNavArgs.LOCAL_DRAFT_EID);
        }
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    @NonNull
    public ApiCall<TestSummaryRemote> createDraftTest(@NonNull CreateTestBody body) {
        return ApiClient.get().api().createTest(body)
                .andThen(summary -> {
                    if (summary != null) {
                        cacheDraftSummary(summary);
                    }
                });
    }

    @NonNull
    public ApiCall<TestSummaryRemote> updateDraftTest(long testId, @NonNull UpdateTestBody body) {
        return ApiClient.get().api().updateTest(testId, body)
                .andThen(summary -> {
                    if (summary != null) {
                        cacheDraftSummary(summary);
                    }
                });
    }

    @NonNull
    public ApiCall<List<OwnerQuestionRemote>> uploadDraftQuestionsBulk(
            long testId,
            @NonNull BulkQuestionsBody body
    ) {
        return ApiClient.get().api().addQuestionsBulk(testId, body);
    }

    @NonNull
    public ApiCall<List<OwnerQuestionRemote>> fetchOwnedQuestions(long testId) {
        return ApiClient.get().api().ownedTestQuestions(testId);
    }

    public void cacheDraftSummary(@NonNull TestSummaryRemote summary) {
        StudyYDb.ExamInformation cached = cacheTestSummary(summary, true, "MINE");
        if (cached.status == null && testDao != null) {
            cached.status = TestSummaryRemote.DRAFT;
            testDao.upsertExam(cached);
        }
    }

    public void cacheDraftWithQuestions(
            @NonNull TestSummaryRemote summary,
            @NonNull List<OwnerQuestionRemote> ownerQuestions
    ) {
        List<OwnerQuestionRemote> sorted = new ArrayList<>(ownerQuestions);
        sorted.sort(Comparator.comparingInt(OwnerQuestionRemote::getQuestionOrder));
        StudyYDb.ExamInformation entity = cacheOwnerTest(summary, sorted, "MINE");
        if (testDao != null) {
            if (entity.status == null || entity.status.isEmpty()) {
                entity.status = TestSummaryRemote.DRAFT;
            }
            entity.questionNum = Math.max(entity.questionNum, sorted.size());
            entity.questions = GsonFactory.get().toJson(deserializeQuestions(entity.questions));
            testDao.upsertExam(entity);
        }
    }
}
