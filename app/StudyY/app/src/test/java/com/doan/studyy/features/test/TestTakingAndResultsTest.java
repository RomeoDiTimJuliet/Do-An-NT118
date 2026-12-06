package com.doan.studyy.features.test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.GsonFactory;
import com.doan.studyy.core.network.TokenStore;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.doan.studyy.features.test.data.TestDetailsRepository;
import com.doan.studyy.features.test.data.TestRepository;
import com.doan.studyy.features.test.data.TestReviewWrongRepository;
import com.doan.studyy.features.test.data.TestTakingRepository;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.ReviewWrong;
import com.doan.studyy.features.test.data.model.TestBox;
import com.doan.studyy.features.test.data.model.TestDetails;
import com.doan.studyy.features.test.data.model.TestEdit;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.data.model.TestSetting;
import com.doan.studyy.features.test.viewmodel.TestReviewWrongViewModel;
import com.doan.studyy.features.test.viewmodel.TestTakingViewModel;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

/**
 * Unit tests for {@link TestRepository} helpers, {@code features/test} models,
 * {@link TestNavArgs}, and {@link TestTakingRepository.SessionData} / {@link StudyYDb}
 * test-taking & results invariants.
 */
public class TestTakingAndResultsTest {

    private TestDbTestSupport.FkEnforcingTestDao fakeDao;
    private Application stubApp;

    @Before
    public void setUp() throws Exception {
        TestDbTestSupport.installSyncArchExecutor();
        fakeDao = new TestDbTestSupport.FkEnforcingTestDao();
        TestDbTestSupport.installStubDb(fakeDao);
        stubApp = TestDbTestSupport.createStubApplication();
    }

    @After
    public void tearDown() throws Exception {
        ApiClient.clearForTest();
        TestDbTestSupport.clearStubDb();
        TestDbTestSupport.clearSyncArchExecutor();
    }

    /** Package-boundary harness exposing {@link TestRepository}'s protected helpers. */
    private static final class RepoHarness extends TestRepository {
        static String mergeTabs(String existing, String tag) {
            return mergeTabType(existing, tag);
        }

        StudyYDb.ExamInformation mapSummary(TestSummaryRemote remote, boolean owner, String tab) {
            return cacheTestSummary(remote, owner, tab);
        }

        StudyYDb.ExamInformation mapDetail(TestDetailRemote remote, boolean owner, String tab) {
            return cacheTestDetail(remote, owner, tab);
        }

        StudyYDb.ExamInformation mapOwner(TestSummaryRemote summary, List<OwnerQuestionRemote> qs, String tab) {
            return cacheOwnerTest(summary, qs, tab);
        }
    }

    // ------------------------------------------------- TestRepository helpers

    @Test
    public void parseIsoToEpochMsHandlesValidInvalidAndNullInputs() {
        String iso = "2026-12-04T04:15:30Z";
        assertEquals(Instant.parse(iso).toEpochMilli(), TestRepository.parseIsoToEpochMs(" " + iso + " "));
        assertEquals(0L, TestRepository.parseIsoToEpochMs(null));
        assertEquals(0L, TestRepository.parseIsoToEpochMs(""));
        assertEquals(0L, TestRepository.parseIsoToEpochMs("   "));
        assertEquals(0L, TestRepository.parseIsoToEpochMs("not-an-iso-timestamp"));
    }

    @Test
    public void durationSecondsAndMinutesConvertConsistently() {
        assertEquals(0, TestRepository.durationSecondsToMinutes(0));
        assertEquals(0, TestRepository.durationSecondsToMinutes(-120));
        assertEquals(1, TestRepository.durationSecondsToMinutes(1));
        assertEquals(1, TestRepository.durationSecondsToMinutes(30));
        assertEquals(1, TestRepository.durationSecondsToMinutes(89));
        assertEquals(2, TestRepository.durationSecondsToMinutes(90));
        assertEquals(15, TestRepository.durationSecondsToMinutes(900));

        assertEquals(60, TestRepository.minutesToDurationSeconds(0));
        assertEquals(60, TestRepository.minutesToDurationSeconds(-5));
        assertEquals(60, TestRepository.minutesToDurationSeconds(1));
        assertEquals(900, TestRepository.minutesToDurationSeconds(15));
    }

    @Test
    public void choiceIndexAndCharHelpersRoundTripSafely() {
        assertEquals('A', TestRepository.indexToChoiceChar(0));
        assertEquals('B', TestRepository.indexToChoiceChar(1));
        assertEquals('C', TestRepository.indexToChoiceChar(2));
        assertEquals('D', TestRepository.indexToChoiceChar(3));
        assertEquals('0', TestRepository.indexToChoiceChar(-1));
        assertEquals('0', TestRepository.indexToChoiceChar(4));

        assertEquals(0, TestRepository.choiceCharToIndex('A'));
        assertEquals(0, TestRepository.choiceCharToIndex('a'));
        assertEquals(1, TestRepository.choiceCharToIndex('B'));
        assertEquals(2, TestRepository.choiceCharToIndex('c'));
        assertEquals(3, TestRepository.choiceCharToIndex('D'));
        assertEquals(0, TestRepository.choiceCharToIndex('1'));
        assertEquals(3, TestRepository.choiceCharToIndex('4'));
        assertEquals(-1, TestRepository.choiceCharToIndex('0'));
        assertEquals(-1, TestRepository.choiceCharToIndex('E'));
    }

    @Test
    public void mergeTabTypeDeduplicatesAndPreservesOrder() {
        assertEquals("EXPLORE", RepoHarness.mergeTabs(null, "EXPLORE"));
        assertEquals("EXPLORE", RepoHarness.mergeTabs("", "EXPLORE"));
        assertEquals("EXPLORE,MINE", RepoHarness.mergeTabs("EXPLORE", "MINE"));
        assertEquals("EXPLORE,MINE", RepoHarness.mergeTabs("EXPLORE, MINE", "EXPLORE"));
        assertEquals("MINE", RepoHarness.mergeTabs("MINE", null));
        assertEquals("MINE", RepoHarness.mergeTabs("MINE", "   "));
    }

    @Test
    public void jsonSerializationHelpersHandleValidAndMalformedJson() {
        List<Question> original = Arrays.asList(
                new Question(10L, 1, "Q1", "A1", "B1", "C1", null, 1, new long[]{101L, 102L, 103L, 0L}),
                new Question(20L, 2, "Q2", "A2", "B2", null, null, 0, new long[]{201L, 202L, 0L, 0L})
        );
        String json = TestRepository.serializeQuestions(original);
        List<Question> decoded = TestRepository.deserializeQuestions(json);
        assertEquals(2, decoded.size());
        assertEquals(10L, decoded.get(0).getQuestionId());
        assertEquals(3, decoded.get(0).getOptionCount());
        assertEquals(102L, decoded.get(0).getOptionId(1));
        assertEquals(2, decoded.get(1).getOptionCount());

        assertTrue(TestRepository.deserializeQuestions(null).isEmpty());
        assertTrue(TestRepository.deserializeQuestions("").isEmpty());
        assertTrue(TestRepository.deserializeQuestions("{broken-json").isEmpty());

        assertEquals(Arrays.asList(10L, 20L), TestRepository.deserializeQuestionIds("[10,20]"));
        assertTrue(TestRepository.deserializeQuestionIds("bad").isEmpty());

        List<List<Long>> optIds = TestRepository.deserializeOptionIds("[[101,102],[201,202]]");
        assertEquals(2, optIds.size());
        assertEquals(Arrays.asList(101L, 102L), optIds.get(0));
        assertTrue(TestRepository.deserializeOptionIds(null).isEmpty());
    }

    @Test
    public void cacheMappersSortQuestionsAndExtractAnswerKeysAndOptionIds() {
        Gson gson = GsonFactory.get();
        RepoHarness harness = new RepoHarness();

        TestSummaryRemote summary = gson.fromJson(
                "{\"id\":77,\"code\":\"CODE77\",\"title\":\"Đề Toán\",\"description\":\"Ôn tập\","
                        + "\"durationSeconds\":1200,\"questionCount\":2,\"status\":\"DRAFT\"}",
                TestSummaryRemote.class
        );
        assertNotNull(summary);

        Type ownerListType = new TypeToken<List<OwnerQuestionRemote>>() {}.getType();
        List<OwnerQuestionRemote> ownerQuestions = gson.fromJson(
                "[{\"id\":502,\"questionOrder\":2,\"content\":\"Câu 2\","
                        + "\"options\":[{\"id\":904,\"optionOrder\":2,\"content\":\"B2\",\"correct\":true},"
                        + "{\"id\":903,\"optionOrder\":1,\"content\":\"A2\",\"correct\":false}]},"
                        + "{\"id\":501,\"questionOrder\":1,\"content\":\"Câu 1\","
                        + "\"options\":[{\"id\":901,\"optionOrder\":1,\"content\":\"A1\",\"correct\":false},"
                        + "{\"id\":902,\"optionOrder\":2,\"content\":\"B1\",\"correct\":false},"
                        + "{\"id\":905,\"optionOrder\":3,\"content\":\"C1\",\"correct\":true}]}]",
                ownerListType
        );
        assertNotNull(ownerQuestions);

        StudyYDb.ExamInformation ownerExam = harness.mapOwner(summary, ownerQuestions, "MINE");
        assertEquals(77L, ownerExam.eid);
        assertEquals("CODE77", ownerExam.code);
        assertEquals("DRAFT", ownerExam.status);
        assertTrue(ownerExam.isOwner);
        assertEquals("MINE", ownerExam.tabType);
        assertEquals("CB", ownerExam.answers);

        List<Question> mapped = TestRepository.deserializeQuestions(ownerExam.questions);
        assertEquals(2, mapped.size());
        assertEquals(501L, mapped.get(0).getQuestionId());
        assertEquals(2, mapped.get(0).getCorrectOption());
        assertEquals(905L, mapped.get(0).getOptionId(2));
        assertEquals(502L, mapped.get(1).getQuestionId());
        assertEquals(1, mapped.get(1).getCorrectOption());
        assertEquals("A2", mapped.get(1).getOption1());
        assertEquals("B2", mapped.get(1).getOption2());
        assertEquals(2, mapped.get(1).getOptionCount());

        TestDetailRemote detail = gson.fromJson(
                "{\"id\":88,\"code\":\"PUB88\",\"title\":\"Đề Lý\",\"description\":\"Cơ học\","
                        + "\"durationSeconds\":900,\"questionCount\":1,\"publishedAt\":\"2026-12-01T00:00:00Z\","
                        + "\"questions\":[{\"id\":601,\"questionOrder\":1,\"content\":\"F=ma\","
                        + "\"options\":[{\"id\":802,\"optionOrder\":2,\"content\":\"Đúng\"},"
                        + "{\"id\":801,\"optionOrder\":1,\"content\":\"Sai\"}]}]}",
                TestDetailRemote.class
        );
        assertNotNull(detail);
        StudyYDb.ExamInformation detailExam = harness.mapDetail(detail, false, "EXPLORE");
        assertEquals(88L, detailExam.eid);
        assertEquals(TestSummaryRemote.PUBLISHED, detailExam.status);
        assertFalse(detailExam.isOwner);
        assertEquals("EXPLORE", detailExam.tabType);
        List<Question> detailQs = TestRepository.deserializeQuestions(detailExam.questions);
        assertEquals(1, detailQs.size());
        assertEquals("Sai", detailQs.get(0).getOption1());
        assertEquals("Đúng", detailQs.get(0).getOption2());
        assertEquals(801L, detailQs.get(0).getOptionId(0));
        assertEquals(802L, detailQs.get(0).getOptionId(1));

        StudyYDb.ExamInformation summaryExam = harness.mapSummary(summary, true, "MINE");
        assertEquals(77L, summaryExam.eid);
        assertEquals("Đề Toán", summaryExam.givenTitle);
        assertTrue(summaryExam.isOwner);
    }

    // --------------------------------------------------- feature models & args

    @Test
    public void questionModelSupportsOptionIdsCountAndBoundsSafety() {
        Question legacy = new Question("1+1=?", "1", "2", "3", "4", 1);
        assertEquals("1+1=?", legacy.getContent());
        assertEquals(4, legacy.getOptionCount());
        assertEquals(0L, legacy.getOptionId(0));
        assertEquals(0L, legacy.getOptionId(-1));
        assertEquals(0L, legacy.getOptionId(4));
        assertEquals("2", legacy.getOptionText(1));
        assertNull(legacy.getOptionText(-1));
        assertNull(legacy.getOptionText(4));

        Question twoOption = new Question(
                100L, 1, "True/False", "True", "False", "", null, 0,
                new long[]{11L, 12L}
        );
        assertEquals(100L, twoOption.getQuestionId());
        assertEquals(1, twoOption.getQuestionOrder());
        assertEquals(2, twoOption.getOptionCount());
        assertEquals(11L, twoOption.getOptionId(0));
        assertEquals(12L, twoOption.getOptionId(1));
        assertEquals(0L, twoOption.getOptionId(2));
        assertEquals(0L, twoOption.getOptionId(3));
    }

    @Test
    public void testBoxModelPreservesBackwardCompatibilityAndIds() {
        TestBox legacy = new TestBox("123", "Title", "Desc");
        assertEquals("123", legacy.getId());
        assertEquals(123L, legacy.getTestId());
        assertEquals("Title", legacy.getTitle());
        assertEquals("Desc", legacy.getDescription());

        TestBox nonNumeric = new TestBox("abc", "Title", "Desc");
        assertEquals(0L, nonNumeric.getTestId());

        TestBox empty = new TestBox(null, "Title", "Desc");
        assertEquals(0L, empty.getTestId());

        TestBox full = new TestBox(45L, 90L, "C45", "Full", "Sub", "PUBLISHED", true, 12, 600);
        assertEquals("45", full.getId());
        assertEquals(45L, full.getTestId());
        assertEquals(90L, full.getAttemptId());
        assertEquals("C45", full.getCode());
        assertEquals("PUBLISHED", full.getStatus());
        assertTrue(full.isOwner());
        assertEquals(12, full.getQuestionCount());
        assertEquals(600, full.getDurationSeconds());
    }

    @Test
    public void testDetailsReviewWrongEditAndSettingModelsKeepContract() {
        TestDetails legacyDetails = new TestDetails("Đề A", 10, 15, "Mô tả");
        assertEquals("Đề A", legacyDetails.getTitle());
        assertEquals(10, legacyDetails.getQuestionCount());
        assertEquals(15, legacyDetails.getMinutes());
        assertEquals(900, legacyDetails.getDurationSeconds());
        assertEquals("Mô tả", legacyDetails.getSubject());

        TestDetails fullDetails = new TestDetails(5L, "CD5", "Đề B", 20, 1200, 20, "Lý", "DRAFT", true);
        assertEquals(5L, fullDetails.getTestId());
        assertEquals("CD5", fullDetails.getCode());
        assertEquals("DRAFT", fullDetails.getStatus());
        assertTrue(fullDetails.isOwner());

        ReviewWrong legacyWrong = new ReviewWrong(2, "Q?", "A", "B");
        assertEquals(2, legacyWrong.getQuestionIndex());
        assertEquals("Q?", legacyWrong.getQuestionText());
        assertEquals("A", legacyWrong.getPickedOptionText());
        assertEquals("B", legacyWrong.getCorrectOptionText());

        String[] optTexts = new String[]{"A", "B", "C", "D"};
        long[] optIds = new long[]{1L, 2L, 3L, 4L};
        ReviewWrong fullWrong = new ReviewWrong(0, 99L, "Q?", "A", "C", optTexts, optIds, 2);
        assertEquals(99L, fullWrong.getQuestionId());
        assertArrayEquals(optTexts, fullWrong.getOptionTexts());
        assertArrayEquals(optIds, fullWrong.getOptionIds());
        assertEquals(2, fullWrong.getCorrectOptionIndex());

        TestEdit legacyEdit = new TestEdit("T", 10, "D", "Q1", 5, true, false, true);
        assertEquals("T", legacyEdit.getTitle());
        assertEquals(0L, legacyEdit.getTestId());

        TestEdit fullEdit = new TestEdit(7L, "T", 10, "D", "Q1", 5, true, false, true, "DRAFT", "XYZ");
        assertEquals(7L, fullEdit.getTestId());
        assertEquals("DRAFT", fullEdit.getStatus());
        assertEquals("XYZ", fullEdit.getCode());

        TestSetting setting = new TestSetting(11L, "Name", "15", "Desc", false, false, true);
        assertEquals(11L, setting.getTestId());
        assertEquals("Name", setting.getTestName());
        assertEquals("15", setting.getDuration());
    }

    @Test
    public void navArgsConstantsMatchBundleContract() {
        assertEquals("testId", TestNavArgs.ARG_TEST_ID);
        assertEquals("attemptId", TestNavArgs.ARG_ATTEMPT_ID);
        assertEquals("isOwner", TestNavArgs.ARG_IS_OWNER);
        assertEquals("testStatus", TestNavArgs.ARG_TEST_STATUS);
        assertEquals("retryWrong", TestNavArgs.ARG_RETRY_WRONG);
        assertEquals("readOnly", TestNavArgs.ARG_READ_ONLY);
        assertEquals("startIndex", TestNavArgs.ARG_START_INDEX);
        assertEquals("finished", TestNavArgs.ARG_FINISHED);
        assertEquals("bookmark", TestNavArgs.ARG_BOOKMARK);
        assertEquals("not finished", TestNavArgs.ARG_NOT_FINISHED);
        assertEquals(-1L, TestNavArgs.LOCAL_DRAFT_EID);
    }

    // ----------------------------------------- taking & results state checks

    @Test
    public void sessionDataStoresTakingAndReadOnlyStateAccurately() {
        List<Question> questions = Collections.singletonList(
                new Question(1L, 1, "Q", "A", "B", null, null, 0, new long[]{10L, 11L})
        );
        TestTakingRepository.SessionData session = new TestTakingRepository.SessionData(
                5L, 99L, 12L, "Đề kiểm tra", questions,
                "A", "B", "1", 0, 1_700_000_000_000L, 600L, false, true
        );
        assertEquals(5L, session.testId);
        assertEquals(99L, session.attemptId);
        assertEquals(12L, session.tid);
        assertEquals("Đề kiểm tra", session.testTitle);
        assertEquals(1, session.questions.size());
        assertEquals("A", session.answerKey);
        assertEquals("B", session.userChoice);
        assertEquals("1", session.flagged);
        assertEquals(0, session.currentIndex);
        assertEquals(600L, session.durationSeconds);
        assertFalse(session.retryWrong);
        assertTrue(session.readOnly);
    }

    // ------------------------------ Gate 2 regression: RoomDB FK guards

    @Test
    public void prepareRetryWrongQuestionsWithoutCachedExamCreatesStubExamBeforeTestRecord()
            throws Exception {
        TestReviewWrongRepository repo = new TestReviewWrongRepository(stubApp);
        assertNull(fakeDao.getExam(501L));

        ReviewWrong item = new ReviewWrong(
                0, 9001L, "Câu 1?", "Sai", "Đúng",
                new String[]{"Đúng", "Sai", null, null},
                new long[]{11L, 12L, 0L, 0L},
                0
        );
        repo.prepareRetryWrongQuestions(501L, Collections.singletonList(item), () -> { });
        TestDbTestSupport.awaitDbExecutor();

        StudyYDb.ExamInformation stubExam = fakeDao.getExam(501L);
        assertNotNull("Stub ExamInformation must be created before TestRecord", stubExam);
        assertEquals(501L, stubExam.eid);

        StudyYDb.TestRecord wrongRecord = fakeDao.getWrongRetryTestRecord(501L);
        assertNotNull("Wrong retry TestRecord must be inserted without SQLiteConstraintException", wrongRecord);
        assertTrue(wrongRecord.Wrong);
        assertEquals(0L, wrongRecord.attemptId);
        assertEquals(1, TestRepository.deserializeQuestions(wrongRecord.wrongQuestions).size());
    }

    @Test
    public void startOrResumeAttemptWithoutCachedExamCreatesStubExamBeforeTestRecord()
            throws Exception {
        MockWebServer server = new MockWebServer();
        server.start();
        try {
            TestTokenStore tokenStore = new TestTokenStore();
            tokenStore.accessToken = "token-details";
            ApiClient.installForTest(server.url("/api/v1/"), tokenStore);

            server.enqueue(new MockResponse()
                    .setResponseCode(200)
                    .setBody("{\"success\":true,\"message\":\"ok\",\"data\":{"
                            + "\"attemptId\":777,\"testId\":502,\"attemptNo\":1,"
                            + "\"totalQuestions\":3,\"expiresAt\":\"2099-01-01T00:00:00Z\"}}"));

            assertNull(fakeDao.getExam(502L));
            TestDetailsRepository repo = new TestDetailsRepository(stubApp);
            long attemptId = repo.startOrResumeAttempt(502L);

            assertEquals(777L, attemptId);
            StudyYDb.ExamInformation stubExam = fakeDao.getExam(502L);
            assertNotNull("Stub ExamInformation must be created before TestRecord", stubExam);
            assertEquals(3, stubExam.questionNum);

            StudyYDb.TestRecord record = fakeDao.getTestRecordByAttemptId(777L);
            assertNotNull("TestRecord must be inserted without SQLiteConstraintException", record);
            assertEquals(502L, record.eid);
            assertEquals("000", record.userChoice);
        } finally {
            server.shutdown();
        }
    }

    @Test
    public void saveLocalSubmissionResultWithoutCachedExamOrTestRecordCreatesParentRowsBeforeResult() {
        TestTakingRepository repo = new TestTakingRepository(stubApp);
        assertNull(fakeDao.getExam(503L));
        assertTrue(fakeDao.records.isEmpty());
        assertTrue(fakeDao.results.isEmpty());

        repo.saveLocalSubmissionResult(
                503L,
                0L,
                999L, // stale/missing tid must not cause FK failure on Result insert
                "Đề Offline",
                4,
                1,
                5,
                120L,
                "ABCDA",
                "00100"
        );

        StudyYDb.ExamInformation exam = fakeDao.getExam(503L);
        assertNotNull("Stub ExamInformation must be created first", exam);

        List<StudyYDb.TestRecord> records = fakeDao.getTestRecordsByExamId(503L);
        assertEquals(1, records.size());
        assertTrue(records.get(0).Finish);

        StudyYDb.Result result = fakeDao.getLatestResultByExamId(503L);
        assertNotNull("Result must be inserted with valid tid FK", result);
        assertEquals(records.get(0).tid, result.tid);
        assertEquals(4, result.corrects);
        assertEquals(1, result.wrongs);
    }

    // --------------------- Gate 2 regression: ViewModel guards & timer safety

    @Test
    public void testTakingSubmitTransientFailurePreservesAndRestoresTimerAndAllowsRetry()
            throws Exception {
        MockWebServer server = new MockWebServer();
        server.start();
        try {
            TestTokenStore tokenStore = new TestTokenStore();
            tokenStore.accessToken = "token-taking";
            ApiClient.installForTest(server.url("/api/v1/"), tokenStore);

            TestTakingViewModel vm = new TestTakingViewModel(stubApp);
            vm.setSessionForTest(
                    Collections.singletonList(new Question(1L, 1, "Q1", "A", "B", null, null, 0, new long[]{10L, 11L})),
                    "",
                    "A"
            );
            setLongField(vm, "testId", 10L);
            setLongField(vm, "attemptId", 200L);
            setLongField(vm, "durationSeconds", 120L);
            vm.setEndTime(System.currentTimeMillis() + 60_000L);

            assertNotNull("Timer must be active before submit", getField(vm, "countDownTimer"));

            // 1. Transient 503 failure on submit
            server.enqueue(new MockResponse()
                    .setResponseCode(503)
                    .setBody("{\"success\":false,\"message\":\"Tạm thời gián đoạn\"}"));
            CountDownLatch errLatch = new CountDownLatch(1);
            vm.getActionError().observeForever(msg -> {
                if (msg != null) {
                    errLatch.countDown();
                }
            });

            vm.submitTest();
            assertTrue("Expected actionError on transient submit failure",
                    errLatch.await(5, TimeUnit.SECONDS));

            assertFalse(vm.isSubmitting());
            assertFalse(vm.isFinished());
            assertNotNull("Timer must remain active after transient submit failure",
                    getField(vm, "countDownTimer"));

            // 2. Verify restoreTimerAfterTransientSubmitFailure restarts timer even if null
            setField(vm, "countDownTimer", null);
            Method restoreMethod = TestTakingViewModel.class
                    .getDeclaredMethod("restoreTimerAfterTransientSubmitFailure");
            restoreMethod.setAccessible(true);
            restoreMethod.invoke(vm);
            assertNotNull("Timer must be restarted when remainingMs > 0",
                    getField(vm, "countDownTimer"));

            // 3. Subsequent retry succeeds and stops the timer
            server.enqueue(new MockResponse()
                    .setResponseCode(200)
                    .setBody("{\"success\":true,\"message\":\"ok\",\"data\":{"
                            + "\"attemptId\":200,\"testId\":10,\"attemptNo\":1,"
                            + "\"totalQuestions\":1,\"correctCount\":1,\"wrongCount\":0,"
                            + "\"closedReason\":\"USER_SUBMITTED\",\"submittedAt\":\"2026-12-04T04:40:00Z\"}}"));
            CountDownLatch navLatch = new CountDownLatch(1);
            vm.getSubmittedNavigation().observeForever(nav -> {
                if (nav != null) {
                    navLatch.countDown();
                }
            });

            vm.submitTest();
            assertTrue("Expected submittedNavigation on retry success",
                    navLatch.await(5, TimeUnit.SECONDS));

            assertTrue(vm.isFinished());
            assertFalse(vm.isSubmitting());
            assertNull("Timer must be stopped after successful submission",
                    getField(vm, "countDownTimer"));
        } finally {
            server.shutdown();
        }
    }

    @Test
    public void reviewWrongViewModelEmitsActionErrorWhenTestIdInvalidOrWrongListEmpty() {
        TestReviewWrongViewModel vm = new TestReviewWrongViewModel(stubApp);

        // Invalid testId <= 0 with non-empty wrong items
        vm.setWrongQuestions(Collections.singletonList(new ReviewWrong(0, "Q?", "B", "A")));
        vm.prepareRetryWrongQuestions(0L);
        assertEquals("Không có câu sai để làm lại.", vm.getActionError().getValue());
        assertFalse(Boolean.TRUE.equals(vm.getRetryReadyEvent().getValue()));

        // Valid testId with empty wrong items
        vm.clearActionError();
        vm.setWrongQuestions(Collections.emptyList());
        vm.prepareRetryWrongQuestions(55L);
        assertEquals("Không có câu sai để làm lại.", vm.getActionError().getValue());
        assertFalse(Boolean.TRUE.equals(vm.getRetryReadyEvent().getValue()));
    }

    // --------------------------------------------------------- reflection utils

    private static void setLongField(@NonNull Object target, @NonNull String name, long value)
            throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.setLong(target, value);
    }

    private static void setField(@NonNull Object target, @NonNull String name, @Nullable Object value)
            throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    @Nullable
    private static Object getField(@NonNull Object target, @NonNull String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static final class TestTokenStore implements TokenStore {
        @Nullable String accessToken;
        @Nullable String refreshToken;

        @Override
        @Nullable
        public String getAccessToken() {
            return accessToken;
        }

        @Override
        @Nullable
        public String getRefreshToken() {
            return refreshToken;
        }

        @Override
        public void saveSession(@NonNull AuthSession session) {
            accessToken = session.getAccessToken();
            refreshToken = session.getRefreshToken();
        }

        @Override
        public void clear() {
            accessToken = null;
            refreshToken = null;
        }

        @Override
        public boolean isLoggedIn() {
            return accessToken != null;
        }
    }
}
