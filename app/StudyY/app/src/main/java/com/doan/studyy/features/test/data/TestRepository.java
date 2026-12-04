package com.doan.studyy.features.test.data;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.base.BaseRepository;
import com.doan.studyy.core.network.GsonFactory;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.model.Question;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public abstract class TestRepository extends BaseRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    // luồng nền dùng chung cho các thao tác đọc/ghi RoomDB của module Test
    protected static final ExecutorService DB_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "studyy-test-db");
        thread.setDaemon(true);
        return thread;
    });

    // handler đẩy kết quả từ luồng nền về main thread
    protected static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static final Type QUESTION_LIST_TYPE = new TypeToken<List<Question>>() {}.getType();
    private static final Type LONG_LIST_TYPE = new TypeToken<List<Long>>() {}.getType();
    private static final Type OPTION_IDS_LIST_TYPE = new TypeToken<List<List<Long>>>() {}.getType();

    @Nullable
    protected final Application application;
    // DAO truy cập các bảng đề thi, lượt làm bài và kết quả trong StudyYDb
    @Nullable
    protected final StudyYDb.TestDao testDao;

    /** Constructor tương thích cho các màn chưa cần truy cập Application/RoomDB. */
    protected TestRepository() {
        super();
        this.application = null;
        this.testDao = null;
    }

    public TestRepository(@NonNull Application application) {
        super();
        this.application = application;
        this.testDao = StudyYDb.getInstance(application).testDao();
    }

    // ==================== DỮ LIỆU CỤC BỘ (ROOMDB) ====================

    public static long parseIsoToEpochMs(@Nullable String iso) {
        if (iso == null || iso.trim().isEmpty()) {
            return 0L;
        }
        try {
            return Instant.parse(iso.trim()).toEpochMilli();
        } catch (Exception ignored) {
            return 0L;
        }
    }

    public static int durationSecondsToMinutes(int durationSeconds) {
        if (durationSeconds <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(durationSeconds / 60.0));
    }

    public static int minutesToDurationSeconds(int minutes) {
        return Math.max(1, minutes) * 60;
    }

    public static char indexToChoiceChar(int index) {
        if (index >= 0 && index < 4) {
            return (char) ('A' + index);
        }
        return '0';
    }

    public static int choiceCharToIndex(char ch) {
        char upper = Character.toUpperCase(ch);
        if (upper >= 'A' && upper <= 'D') {
            return upper - 'A';
        }
        if (upper >= '1' && upper <= '4') {
            return upper - '1';
        }
        return -1;
    }

    @NonNull
    public static List<Question> deserializeQuestions(@Nullable String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            List<Question> parsed = GsonFactory.get().fromJson(json, QUESTION_LIST_TYPE);
            return parsed == null ? new ArrayList<>() : parsed;
        } catch (RuntimeException ignored) {
            return new ArrayList<>();
        }
    }

    @NonNull
    public static String serializeQuestions(@Nullable List<Question> questions) {
        return GsonFactory.get().toJson(questions == null ? new ArrayList<>() : questions);
    }

    @NonNull
    public static List<Long> deserializeQuestionIds(@Nullable String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            List<Long> parsed = GsonFactory.get().fromJson(json, LONG_LIST_TYPE);
            return parsed == null ? new ArrayList<>() : parsed;
        } catch (RuntimeException ignored) {
            return new ArrayList<>();
        }
    }

    @NonNull
    public static List<List<Long>> deserializeOptionIds(@Nullable String json) {
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            List<List<Long>> parsed = GsonFactory.get().fromJson(json, OPTION_IDS_LIST_TYPE);
            return parsed == null ? new ArrayList<>() : parsed;
        } catch (RuntimeException ignored) {
            return new ArrayList<>();
        }
    }

    @NonNull
    protected static String mergeTabType(@Nullable String existingTabType, @Nullable String tag) {
        Set<String> tags = new LinkedHashSet<>();
        if (existingTabType != null && !existingTabType.trim().isEmpty()) {
            for (String part : existingTabType.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    tags.add(trimmed);
                }
            }
        }
        if (tag != null && !tag.trim().isEmpty()) {
            tags.add(tag.trim());
        }
        StringBuilder sb = new StringBuilder();
        for (String item : tags) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(item);
        }
        return sb.toString();
    }

    protected long upsertTestRecordSafely(@NonNull StudyYDb.TestRecord record) {
        if (testDao == null) {
            return 0L;
        }
        return testDao.upsertTestRecord(record);
    }

    protected long upsertResultSafely(@NonNull StudyYDb.Result result) {
        if (testDao == null) {
            return 0L;
        }
        return testDao.upsertResult(result);
    }

    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    @NonNull
    protected StudyYDb.ExamInformation cacheTestSummary(
            @NonNull TestSummaryRemote remote,
            boolean isOwner,
            @Nullable String tabTag
    ) {
        StudyYDb.ExamInformation existing = testDao != null ? testDao.getExam(remote.getId()) : null;
        StudyYDb.ExamInformation entity = existing != null ? existing : new StudyYDb.ExamInformation();
        entity.eid = remote.getId();
        entity.code = !remote.getCode().isEmpty() ? remote.getCode() : (existing != null ? existing.code : null);
        entity.givenTitle = remote.getTitle();
        entity.desc = remote.getDescription();
        entity.questionNum = remote.getQuestionCount() > 0
                ? remote.getQuestionCount()
                : (existing != null ? existing.questionNum : 0);
        entity.givenTime = remote.getDurationSeconds() > 0
                ? remote.getDurationSeconds()
                : (existing != null ? existing.givenTime : 0L);
        if (remote.getStatus() != null) {
            entity.status = remote.getStatus();
        } else if (entity.status == null && remote.getPublishedAt() != null) {
            entity.status = TestSummaryRemote.PUBLISHED;
        }
        entity.isOwner = isOwner || (existing != null && existing.isOwner);
        entity.tabType = mergeTabType(existing != null ? existing.tabType : null, tabTag);
        if (testDao != null) {
            testDao.upsertExam(entity);
        }
        return entity;
    }

    @NonNull
    protected StudyYDb.ExamInformation cacheTestDetail(
            @NonNull TestDetailRemote remote,
            boolean isOwner,
            @Nullable String tabTag
    ) {
        StudyYDb.ExamInformation existing = testDao != null ? testDao.getExam(remote.getId()) : null;
        StudyYDb.ExamInformation entity = existing != null ? existing : new StudyYDb.ExamInformation();
        entity.eid = remote.getId();
        entity.code = !remote.getCode().isEmpty() ? remote.getCode() : (existing != null ? existing.code : null);
        entity.givenTitle = remote.getTitle();
        entity.desc = remote.getDescription();
        entity.givenTime = remote.getDurationSeconds();
        entity.status = TestSummaryRemote.PUBLISHED;
        entity.isOwner = isOwner || (existing != null && existing.isOwner);
        entity.tabType = mergeTabType(existing != null ? existing.tabType : null, tabTag);

        List<TestDetailRemote.Question> remoteQuestions = new ArrayList<>(remote.getQuestions());
        remoteQuestions.sort(Comparator.comparingInt(TestDetailRemote.Question::getQuestionOrder));

        List<Question> mappedQuestions = new ArrayList<>(remoteQuestions.size());
        List<Long> questionIds = new ArrayList<>(remoteQuestions.size());
        List<List<Long>> allOptionIds = new ArrayList<>(remoteQuestions.size());

        for (TestDetailRemote.Question rq : remoteQuestions) {
            questionIds.add(rq.getId());
            List<TestDetailRemote.Option> opts = new ArrayList<>(rq.getOptions());
            opts.sort(Comparator.comparingInt(TestDetailRemote.Option::getOptionOrder));

            String[] texts = new String[4];
            long[] optIds = new long[4];
            List<Long> optIdRow = new ArrayList<>(opts.size());
            for (int i = 0; i < opts.size() && i < 4; i++) {
                TestDetailRemote.Option opt = opts.get(i);
                texts[i] = opt.getContent();
                optIds[i] = opt.getId();
                optIdRow.add(opt.getId());
            }
            allOptionIds.add(optIdRow);
            mappedQuestions.add(new Question(
                    rq.getId(),
                    rq.getQuestionOrder(),
                    rq.getContent(),
                    texts[0],
                    texts[1],
                    texts[2],
                    texts[3],
                    -1,
                    optIds
            ));
        }

        entity.questionNum = remote.getQuestionCount() > 0
                ? remote.getQuestionCount()
                : mappedQuestions.size();
        entity.questions = GsonFactory.get().toJson(mappedQuestions);
        entity.questionIds = GsonFactory.get().toJson(questionIds);
        entity.optionIds = GsonFactory.get().toJson(allOptionIds);
        if (existing == null || existing.answers == null) {
            entity.answers = "";
        }

        if (testDao != null) {
            testDao.upsertExam(entity);
        }
        return entity;
    }

    @NonNull
    protected StudyYDb.ExamInformation cacheOwnerTest(
            @NonNull TestSummaryRemote summary,
            @NonNull List<OwnerQuestionRemote> ownerQuestions,
            @Nullable String tabTag
    ) {
        StudyYDb.ExamInformation existing = testDao != null ? testDao.getExam(summary.getId()) : null;
        StudyYDb.ExamInformation entity = existing != null ? existing : new StudyYDb.ExamInformation();
        entity.eid = summary.getId();
        entity.code = !summary.getCode().isEmpty() ? summary.getCode() : (existing != null ? existing.code : null);
        entity.givenTitle = summary.getTitle();
        entity.desc = summary.getDescription();
        entity.givenTime = summary.getDurationSeconds();
        entity.status = summary.getStatus() != null
                ? summary.getStatus()
                : (existing != null ? existing.status : TestSummaryRemote.DRAFT);
        entity.isOwner = true;
        entity.tabType = mergeTabType(existing != null ? existing.tabType : null, tabTag);

        List<OwnerQuestionRemote> sortedQuestions = new ArrayList<>(ownerQuestions);
        sortedQuestions.sort(Comparator.comparingInt(OwnerQuestionRemote::getQuestionOrder));

        List<Question> mappedQuestions = new ArrayList<>(sortedQuestions.size());
        List<Long> questionIds = new ArrayList<>(sortedQuestions.size());
        List<List<Long>> allOptionIds = new ArrayList<>(sortedQuestions.size());
        StringBuilder answerKey = new StringBuilder();

        for (OwnerQuestionRemote oq : sortedQuestions) {
            questionIds.add(oq.getId());
            List<OwnerQuestionRemote.Option> opts = new ArrayList<>(oq.getOptions());
            opts.sort(Comparator.comparingInt(OwnerQuestionRemote.Option::getOptionOrder));

            String[] texts = new String[4];
            long[] optIds = new long[4];
            List<Long> optIdRow = new ArrayList<>(opts.size());
            int correctIdx = -1;
            for (int i = 0; i < opts.size() && i < 4; i++) {
                OwnerQuestionRemote.Option opt = opts.get(i);
                texts[i] = opt.getContent();
                optIds[i] = opt.getId();
                optIdRow.add(opt.getId());
                if (opt.isCorrect() && correctIdx < 0) {
                    correctIdx = i;
                }
            }
            allOptionIds.add(optIdRow);
            answerKey.append(indexToChoiceChar(correctIdx));
            mappedQuestions.add(new Question(
                    oq.getId(),
                    oq.getQuestionOrder(),
                    oq.getContent(),
                    texts[0],
                    texts[1],
                    texts[2],
                    texts[3],
                    correctIdx,
                    optIds
            ));
        }

        entity.questionNum = summary.getQuestionCount() > 0
                ? summary.getQuestionCount()
                : mappedQuestions.size();
        entity.questions = GsonFactory.get().toJson(mappedQuestions);
        entity.questionIds = GsonFactory.get().toJson(questionIds);
        entity.optionIds = GsonFactory.get().toJson(allOptionIds);
        entity.answers = answerKey.toString();

        if (testDao != null) {
            testDao.upsertExam(entity);
        }
        return entity;
    }
}
