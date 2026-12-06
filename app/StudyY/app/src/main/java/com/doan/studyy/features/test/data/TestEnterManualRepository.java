package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.GsonFactory;
import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.TestEnterManual;
import com.doan.studyy.features.test.data.model.TestNavArgs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Nguồn dữ liệu màn "Soạn câu hỏi thủ công".
 * Chỉ lưu câu hỏi ở trạng thái DRAFT (staging cục bộ hoặc POST /tests/{id}/questions/bulk),
 * tuyệt đối không gọi xuất bản (publishTest).
 */
public class TestEnterManualRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    public TestEnterManualRepository() {
        super();
    }

    public TestEnterManualRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    /**
     * Lưu (hoặc nối thêm) danh sách câu hỏi nháp vào bản nháp cục bộ (LOCAL_DRAFT_EID) trong RoomDB.
     */
    public void stageLocalDraftQuestions(
            @NonNull List<TestEnterManual> items,
            boolean append,
            @NonNull Consumer<Integer> callback
    ) {
        final List<TestEnterManual> snapshot = new ArrayList<>(items);
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(snapshot.size()));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            List<Question> merged = new ArrayList<>();
            StudyYDb.ExamInformation existing = testDao.getExam(TestNavArgs.LOCAL_DRAFT_EID);
            if (append && existing != null) {
                merged.addAll(deserializeQuestions(existing.questions));
            }
            merged.addAll(toQuestionList(snapshot));

            StudyYDb.ExamInformation draft = existing != null ? existing : new StudyYDb.ExamInformation();
            draft.eid = TestNavArgs.LOCAL_DRAFT_EID;
            draft.status = TestSummaryRemote.DRAFT;
            draft.isOwner = true;
            draft.tabType = "LOCAL_DRAFT";
            draft.questionNum = merged.size();
            draft.questions = serializeQuestions(merged);
            draft.answers = buildAnswerKey(merged);
            testDao.upsertExam(draft);

            final int totalCount = merged.size();
            MAIN_HANDLER.post(() -> callback.accept(totalCount));
        });
    }

    @NonNull
    public static List<Question> toQuestionList(@NonNull List<TestEnterManual> items) {
        List<Question> mapped = new ArrayList<>(items.size());
        for (TestEnterManual item : items) {
            if (item == null) {
                continue;
            }
            String title = safeTrim(item.getQuestionTitle());
            if (title.isEmpty()) {
                continue;
            }
            int correctIdx = TestQuestionImportParser.letterToIndex(item.getCorrectAnswer());
            mapped.add(new Question(
                    title,
                    safeTrim(item.getChoiceA()),
                    safeTrim(item.getChoiceB()),
                    safeTrim(item.getChoiceC()),
                    safeTrim(item.getChoiceD()),
                    correctIdx
            ));
        }
        return mapped;
    }

    @NonNull
    private static String buildAnswerKey(@NonNull List<Question> questions) {
        StringBuilder sb = new StringBuilder(questions.size());
        for (Question q : questions) {
            sb.append(indexToChoiceChar(q.getCorrectOption()));
        }
        return sb.toString();
    }

    @NonNull
    private static String safeTrim(@Nullable String value) {
        return value == null ? "" : value.trim();
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    /**
     * Gửi danh sách câu hỏi lên đề thi DRAFT trên server (POST /tests/{id}/questions/bulk)
     * và cập nhật cache RoomDB ở trạng thái DRAFT.
     */
    @NonNull
    public ApiCall<List<OwnerQuestionRemote>> addQuestionsBulkDraft(
            long testId,
            @NonNull List<TestEnterManual> items
    ) {
        BulkQuestionsBody body = TestQuestionImportParser.toBulkQuestionsBody(items);
        body.validateNonEmpty();
        return ApiClient.get().api().addQuestionsBulk(testId, body)
                .andThen(remoteQuestions -> {
                    if (remoteQuestions != null) {
                        cacheAppendedQuestions(testId, remoteQuestions);
                    }
                });
    }

    private void cacheAppendedQuestions(
            long testId,
            @NonNull List<OwnerQuestionRemote> addedRemote
    ) {
        if (testDao == null) {
            return;
        }
        StudyYDb.ExamInformation existing = testDao.getExam(testId);
        StudyYDb.ExamInformation entity = existing != null ? existing : new StudyYDb.ExamInformation();
        entity.eid = testId;
        entity.status = TestSummaryRemote.DRAFT;
        entity.isOwner = true;
        entity.tabType = mergeTabType(existing != null ? existing.tabType : null, "MINE");

        List<Question> mergedQuestions = existing != null
                ? deserializeQuestions(existing.questions)
                : new ArrayList<>();
        List<Long> questionIds = existing != null
                ? deserializeQuestionIds(existing.questionIds)
                : new ArrayList<>();
        List<List<Long>> optionIds = existing != null
                ? deserializeOptionIds(existing.optionIds)
                : new ArrayList<>();

        List<OwnerQuestionRemote> sorted = new ArrayList<>(addedRemote);
        sorted.sort(Comparator.comparingInt(OwnerQuestionRemote::getQuestionOrder));

        for (OwnerQuestionRemote oq : sorted) {
            questionIds.add(oq.getId());
            List<OwnerQuestionRemote.Option> opts = new ArrayList<>(oq.getOptions());
            opts.sort(Comparator.comparingInt(OwnerQuestionRemote.Option::getOptionOrder));

            String[] texts = new String[4];
            long[] optIdArr = new long[4];
            List<Long> optIdRow = new ArrayList<>(opts.size());
            int correctIdx = -1;
            for (int i = 0; i < opts.size() && i < 4; i++) {
                OwnerQuestionRemote.Option opt = opts.get(i);
                texts[i] = opt.getContent();
                optIdArr[i] = opt.getId();
                optIdRow.add(opt.getId());
                if (opt.isCorrect() && correctIdx < 0) {
                    correctIdx = i;
                }
            }
            optionIds.add(optIdRow);
            mergedQuestions.add(new Question(
                    oq.getId(),
                    oq.getQuestionOrder(),
                    oq.getContent(),
                    texts[0],
                    texts[1],
                    texts[2],
                    texts[3],
                    correctIdx,
                    optIdArr
            ));
        }

        entity.questionNum = mergedQuestions.size();
        entity.questions = GsonFactory.get().toJson(mergedQuestions);
        entity.questionIds = GsonFactory.get().toJson(questionIds);
        entity.optionIds = GsonFactory.get().toJson(optionIds);
        entity.answers = buildAnswerKey(mergedQuestions);
        testDao.upsertExam(entity);
    }
}
