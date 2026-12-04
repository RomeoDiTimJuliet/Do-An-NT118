package com.doan.studyy.features.test.data;

import android.app.Application;

import androidx.annotation.NonNull;

import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.TestBookmark;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Nguồn dữ liệu cho màn các câu đã đánh dấu: chỉ đọc và lưu cục bộ trong RoomDB. */
public class TestBookmarkedRepository extends TestRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    public static final class BookmarkedData {
        @NonNull public final List<TestBookmark> items;
        public final boolean readOnly;
        public final long attemptId;
        public final boolean retryWrong;

        public BookmarkedData(
                @NonNull List<TestBookmark> items,
                boolean readOnly,
                long attemptId,
                boolean retryWrong
        ) {
            this.items = items;
            this.readOnly = readOnly;
            this.attemptId = attemptId;
            this.retryWrong = retryWrong;
        }
    }

    public TestBookmarkedRepository() {
        super();
    }

    public TestBookmarkedRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    public void loadBookmarkedQuestions(
            long testId,
            long attemptId,
            @NonNull Consumer<BookmarkedData> callback
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(new BookmarkedData(new ArrayList<>(), false, attemptId, false)));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.ExamInformation exam = testDao.getExam(testId);
            StudyYDb.TestRecord record = resolveRecord(testId, attemptId);
            if (record == null) {
                MAIN_HANDLER.post(() -> callback.accept(new BookmarkedData(new ArrayList<>(), false, attemptId, false)));
                return;
            }

            List<Question> questions = record.Wrong
                    ? deserializeQuestions(record.wrongQuestions)
                    : (exam != null ? deserializeQuestions(exam.questions) : new ArrayList<>());
            String flagged = record.flagged != null ? record.flagged : "";
            int limit = Math.min(flagged.length(), questions.size());

            List<TestBookmark> items = new ArrayList<>();
            for (int i = 0; i < limit; i++) {
                if (flagged.charAt(i) == '1') {
                    String content = questions.get(i).getContent();
                    items.add(new TestBookmark(i, i + 1, content != null ? content : ""));
                }
            }
            BookmarkedData result = new BookmarkedData(
                    items,
                    record.Finish,
                    record.attemptId,
                    record.Wrong
            );
            MAIN_HANDLER.post(() -> callback.accept(result));
        });
    }

    public void selectBookmarkedQuestion(
            long testId,
            long attemptId,
            int index,
            @NonNull Consumer<BookmarkedData> callback
    ) {
        if (testDao == null) {
            MAIN_HANDLER.post(() -> callback.accept(new BookmarkedData(new ArrayList<>(), false, attemptId, false)));
            return;
        }
        DB_EXECUTOR.execute(() -> {
            StudyYDb.TestRecord record = resolveRecord(testId, attemptId);
            boolean readOnly = false;
            long resolvedAttemptId = attemptId;
            boolean retryWrong = false;
            if (record != null) {
                readOnly = record.Finish;
                resolvedAttemptId = record.attemptId;
                retryWrong = record.Wrong;
                testDao.updateTestRecordProgress(
                        record.tid,
                        record.userChoice != null ? record.userChoice : "",
                        record.flagged != null ? record.flagged : "",
                        index
                );
            }
            final BookmarkedData data = new BookmarkedData(new ArrayList<>(), readOnly, resolvedAttemptId, retryWrong);
            MAIN_HANDLER.post(() -> callback.accept(data));
        });
    }

    private StudyYDb.TestRecord resolveRecord(long testId, long attemptId) {
        if (testDao == null) {
            return null;
        }
        StudyYDb.TestRecord record = attemptId > 0L
                ? testDao.getTestRecordByAttemptId(attemptId)
                : testDao.getLatestFinishedTestRecord(testId);
        if (record == null) {
            record = testDao.getActiveTestRecord(testId);
        }
        return record;
    }

    public void fetchBookmarkedQuestions() {
        // Giữ tương thích chữ ký cũ nếu được gọi trực tiếp.
    }
}
