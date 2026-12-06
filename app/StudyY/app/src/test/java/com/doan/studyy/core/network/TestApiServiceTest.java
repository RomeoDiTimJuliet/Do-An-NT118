package com.doan.studyy.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.core.network.body.CreateTestBody;
import com.doan.studyy.core.network.body.SaveAnswerBody;
import com.doan.studyy.core.network.body.UpdateTestBody;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.data.model.TestAttemptMineRemote;
import com.doan.studyy.data.model.TestAttemptRemote;
import com.doan.studyy.data.model.TestDetailRemote;
import com.doan.studyy.data.model.TestPage;
import com.doan.studyy.data.model.TestReviewRemote;
import com.doan.studyy.data.model.TestSummaryRemote;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Black-box acceptance tests for the 17 Test API endpoints in {@link ApiService}
 * and {@link StudyYApi}, {@link ApiClient} public-path auth handling, request body
 * serialization/invariants, and response DTO deserialization.
 */
public class TestApiServiceTest {

    private MockWebServer server;
    private ApiClient client;
    private ApiService api;
    private ApiClientTest.FakeTokenStore tokenStore;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        tokenStore = new ApiClientTest.FakeTokenStore();
        tokenStore.accessToken = "token-1";
        tokenStore.refreshToken = "refresh-1";

        HttpUrl baseUrl = server.url("/api/v1/");
        client = ApiClient.create(baseUrl, tokenStore);
        ApiClient.setInstanceForTest(client);
        api = client.api();
    }

    @After
    public void tearDown() {
        ApiClient.setInstanceForTest(null);
        try {
            server.shutdown();
        } catch (IOException ignored) {
            // No-op on shutdown failure
        }
    }

    // --------------------------------------------------------- 17 endpoints

    @Test
    public void publicTestsSendsQueryAndPaginationWithoutBearer() throws Exception {
        enqueueOk("{\"content\":[{\"id\":10,\"code\":\"MATH01\",\"title\":\"Toán 12\","
                + "\"description\":\"Đề ôn tập\",\"durationSeconds\":900,\"questionCount\":10,"
                + "\"publishedAt\":\"2026-12-01T10:00:00Z\"}],\"totalElements\":1}");

        ApiCall<TestPage<TestSummaryRemote>> call = api.publicTests("toán", 0, 20);
        assertFalse(call.isAuthenticated());
        assertTrue(call.expectsData());

        TestPage<TestSummaryRemote> page = call.execute();
        assertNotNull(page);
        assertEquals(1L, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        assertEquals(10L, page.getContent().get(0).getId());
        assertEquals("MATH01", page.getContent().get(0).getCode());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertNull("Public endpoint must omit Authorization even when logged in",
                request.getHeader("Authorization"));

        HttpUrl url = request.getRequestUrl();
        assertNotNull(url);
        assertEquals("/api/v1/public/tests", url.encodedPath());
        assertEquals("toán", url.queryParameter("q"));
        assertEquals("0", url.queryParameter("page"));
        assertEquals("20", url.queryParameter("size"));
    }

    @Test
    public void publicTestsOmitsNullQueryParam() throws Exception {
        enqueueOk("{\"content\":[],\"page\":{\"totalElements\":0}}");

        TestPage<TestSummaryRemote> page = api.publicTests(null, 1, 15).execute();
        assertNotNull(page);
        assertTrue(page.getContent().isEmpty());
        assertEquals(0L, page.getTotalElements());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertNull(request.getHeader("Authorization"));

        HttpUrl url = request.getRequestUrl();
        assertNotNull(url);
        assertEquals("/api/v1/public/tests", url.encodedPath());
        assertNull(url.queryParameter("q"));
        assertEquals("1", url.queryParameter("page"));
        assertEquals("15", url.queryParameter("size"));
    }

    @Test
    public void publicTestByIdIsPublicGetAndParsesDetail() throws Exception {
        enqueueOk("{\"id\":42,\"code\":\"PHYS42\",\"title\":\"Vật lý\",\"description\":\"Chương 1\","
                + "\"durationSeconds\":1800,\"questionCount\":1,\"publishedAt\":\"2026-12-01T12:00:00Z\","
                + "\"questions\":[{\"id\":101,\"questionOrder\":1,\"content\":\"F = ?\","
                + "\"options\":[{\"id\":1001,\"optionOrder\":1,\"content\":\"m*a\"},"
                + "{\"id\":1002,\"optionOrder\":2,\"content\":\"m/a\"}]}]}");

        ApiCall<TestDetailRemote> call = api.publicTest(42L);
        assertFalse(call.isAuthenticated());
        assertTrue(call.expectsData());

        TestDetailRemote detail = call.execute();
        assertNotNull(detail);
        assertEquals(42L, detail.getId());
        assertEquals("PHYS42", detail.getCode());
        assertEquals(1, detail.getQuestions().size());
        assertEquals(2, detail.getQuestions().get(0).getOptions().size());
        assertEquals(1001L, detail.getQuestions().get(0).getOptions().get(0).getId());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/public/tests/42", request.getPath());
        assertNull(request.getHeader("Authorization"));
    }

    @Test
    public void publicTestByCodeIsPublicGetAndUsesCodePath() throws Exception {
        enqueueOk("{\"id\":42,\"code\":\"AB12CD\",\"title\":\"Hóa học\",\"durationSeconds\":600,"
                + "\"questionCount\":0,\"questions\":[]}");

        ApiCall<TestDetailRemote> call = api.publicTestByCode("AB12CD");
        assertFalse(call.isAuthenticated());
        assertTrue(call.expectsData());

        TestDetailRemote detail = call.execute();
        assertNotNull(detail);
        assertEquals(42L, detail.getId());
        assertEquals("AB12CD", detail.getCode());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/public/tests/code/AB12CD", request.getPath());
        assertNull(request.getHeader("Authorization"));
    }

    @Test
    public void myTestsOmitsStatusWhenNullAndSendsBearer() throws Exception {
        enqueueOk("{\"content\":[{\"id\":7,\"title\":\"Đề nháp\",\"status\":\"DRAFT\"}],\"totalElements\":1}");

        ApiCall<TestPage<TestSummaryRemote>> call = api.myTests(null, 0, 20);
        assertTrue(call.isAuthenticated());
        assertTrue(call.expectsData());

        TestPage<TestSummaryRemote> page = call.execute();
        assertNotNull(page);
        assertEquals(1, page.getContent().size());
        assertEquals(TestSummaryRemote.DRAFT, page.getContent().get(0).getStatus());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        HttpUrl url = request.getRequestUrl();
        assertNotNull(url);
        assertEquals("/api/v1/tests/mine", url.encodedPath());
        assertFalse("Null status must omit the status query parameter",
                url.queryParameterNames().contains("status"));
        assertEquals("0", url.queryParameter("page"));
        assertEquals("20", url.queryParameter("size"));
    }

    @Test
    public void myTestsIncludesStatusWhenProvided() throws Exception {
        enqueueOk("{\"content\":[],\"totalElements\":0}");

        api.myTests(TestSummaryRemote.PUBLISHED, 2, 10).execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        HttpUrl url = request.getRequestUrl();
        assertNotNull(url);
        assertEquals("/api/v1/tests/mine", url.encodedPath());
        assertEquals("PUBLISHED", url.queryParameter("status"));
        assertEquals("2", url.queryParameter("page"));
        assertEquals("10", url.queryParameter("size"));
    }

    @Test
    public void createTestSendsPostWithBearerAndBody() throws Exception {
        enqueueOk("{\"id\":55,\"code\":null,\"title\":\"Đề mới\",\"description\":\"Mô tả\","
                + "\"durationSeconds\":1200,\"questionCount\":0,\"status\":\"DRAFT\"}");

        ApiCall<TestSummaryRemote> call = api.createTest(new CreateTestBody("Đề mới", "Mô tả", 1200));
        assertTrue(call.isAuthenticated());
        assertTrue(call.expectsData());

        TestSummaryRemote created = call.execute();
        assertNotNull(created);
        assertEquals(55L, created.getId());
        assertEquals(TestSummaryRemote.DRAFT, created.getStatus());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/tests", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("Đề mới", body.getString("title"));
        assertEquals("Mô tả", body.getString("description"));
        assertEquals(1200, body.getInt("durationSeconds"));
    }

    @Test
    public void ownedTestSendsGetWithBearer() throws Exception {
        enqueueOk("{\"id\":55,\"title\":\"Đề sở hữu\",\"status\":\"DRAFT\",\"questionCount\":3}");

        ApiCall<TestSummaryRemote> call = api.ownedTest(55L);
        assertTrue(call.isAuthenticated());

        TestSummaryRemote summary = call.execute();
        assertNotNull(summary);
        assertEquals(55L, summary.getId());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/tests/55", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
    }

    @Test
    public void updateTestSendsPatchAndOmitsNullFields() throws Exception {
        enqueueOk("{\"id\":55,\"title\":\"Tiêu đề mới\",\"description\":\"Mô tả cũ\","
                + "\"durationSeconds\":900,\"status\":\"DRAFT\"}");

        ApiCall<TestSummaryRemote> call = api.updateTest(55L, new UpdateTestBody("Tiêu đề mới", null, null));
        assertTrue(call.isAuthenticated());

        TestSummaryRemote updated = call.execute();
        assertNotNull(updated);
        assertEquals("Tiêu đề mới", updated.getTitle());

        RecordedRequest request = server.takeRequest();
        assertEquals("PATCH", request.getMethod());
        assertEquals("/api/v1/tests/55", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("Tiêu đề mới", body.getString("title"));
        assertFalse("Null description must be omitted in PATCH body", body.has("description"));
        assertFalse("Null durationSeconds must be omitted in PATCH body", body.has("durationSeconds"));
    }

    @Test
    public void deleteTestSendsDeleteWithBearerAndAcceptsNoContent() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));

        ApiCall<Void> call = api.deleteTest(55L);
        assertTrue(call.isAuthenticated());
        assertFalse(call.expectsData());

        assertNull(call.execute());

        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/v1/tests/55", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
    }

    @Test
    public void ownedTestQuestionsSendsGetWithBearer() throws Exception {
        enqueueOk("[{\"id\":201,\"questionOrder\":1,\"content\":\"1 + 1 = ?\","
                + "\"options\":[{\"id\":301,\"optionOrder\":1,\"content\":\"2\",\"correct\":true},"
                + "{\"id\":302,\"optionOrder\":2,\"content\":\"3\",\"correct\":false}]}]");

        ApiCall<List<OwnerQuestionRemote>> call = api.ownedTestQuestions(55L);
        assertTrue(call.isAuthenticated());

        List<OwnerQuestionRemote> questions = call.execute();
        assertNotNull(questions);
        assertEquals(1, questions.size());
        assertTrue(questions.get(0).getOptions().get(0).isCorrect());
        assertFalse(questions.get(0).getOptions().get(1).isCorrect());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/tests/55/questions", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
    }

    @Test
    public void addQuestionsBulkSendsPostWithQuestionsArrayAndBearer() throws Exception {
        enqueueOk("[{\"id\":202,\"questionOrder\":1,\"content\":\"Thủ đô Việt Nam?\","
                + "\"options\":[{\"id\":401,\"optionOrder\":1,\"content\":\"Hà Nội\",\"correct\":true},"
                + "{\"id\":402,\"optionOrder\":2,\"content\":\"Huế\",\"correct\":false}]}]");

        BulkQuestionsBody bulk = new BulkQuestionsBody()
                .add("Thủ đô Việt Nam?", Arrays.asList("Hà Nội", "Huế"), 0);

        ApiCall<List<OwnerQuestionRemote>> call = api.addQuestionsBulk(55L, bulk);
        assertTrue(call.isAuthenticated());

        List<OwnerQuestionRemote> saved = call.execute();
        assertNotNull(saved);
        assertEquals(1, saved.size());
        assertEquals(202L, saved.get(0).getId());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/tests/55/questions/bulk", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        JSONObject body = new JSONObject(request.getBody().readUtf8());
        JSONArray questions = body.getJSONArray("questions");
        assertEquals(1, questions.length());
        JSONObject q0 = questions.getJSONObject(0);
        assertEquals("Thủ đô Việt Nam?", q0.getString("content"));
        JSONArray opts = q0.getJSONArray("options");
        assertEquals(2, opts.length());
        assertEquals("Hà Nội", opts.getJSONObject(0).getString("content"));
        assertTrue(opts.getJSONObject(0).getBoolean("correct"));
        assertEquals("Huế", opts.getJSONObject(1).getString("content"));
        assertFalse(opts.getJSONObject(1).getBoolean("correct"));
    }

    @Test
    public void publishTestSendsPostWithBearer() throws Exception {
        enqueueOk("{\"id\":55,\"code\":\"PUB55\",\"title\":\"Đề đã xuất bản\",\"status\":\"PUBLISHED\","
                + "\"publishedAt\":\"2026-12-04T04:00:00Z\"}");

        ApiCall<TestSummaryRemote> call = api.publishTest(55L);
        assertTrue(call.isAuthenticated());

        TestSummaryRemote published = call.execute();
        assertNotNull(published);
        assertEquals(TestSummaryRemote.PUBLISHED, published.getStatus());
        assertEquals("PUB55", published.getCode());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/tests/55/publish", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
    }

    @Test
    public void startTestAttemptSendsPostWithBearer() throws Exception {
        enqueueOk("{\"attemptId\":900,\"testId\":55,\"attemptNo\":1,\"totalQuestions\":10,"
                + "\"startedAt\":\"2026-12-04T04:00:00Z\",\"expiresAt\":\"2026-12-04T04:15:00Z\"}");

        ApiCall<TestAttemptRemote> call = api.startTestAttempt(55L);
        assertTrue(call.isAuthenticated());

        TestAttemptRemote attempt = call.execute();
        assertNotNull(attempt);
        assertEquals(900L, attempt.getAttemptId());
        assertEquals(55L, attempt.getTestId());
        assertEquals(1, attempt.getAttemptNo());
        assertEquals("2026-12-04T04:15:00Z", attempt.getExpiresAt());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/tests/55/attempts", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
    }

    @Test
    public void saveTestAnswerSendsPutWithQuestionAndSelectedOptionIds() throws Exception {
        enqueueOk("{\"questionId\":202,\"selectedOptionId\":401}");

        ApiCall<JsonElement> call = api.saveTestAnswer(900L, 202L, 401L);
        assertTrue(call.isAuthenticated());

        JsonElement result = call.execute();
        assertNotNull(result);
        assertTrue(result.isJsonObject());
        assertEquals(401L, result.getAsJsonObject().get("selectedOptionId").getAsLong());

        RecordedRequest request = server.takeRequest();
        assertEquals("PUT", request.getMethod());
        assertEquals("/api/v1/attempts/900/answer", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals(202L, body.getLong("questionId"));
        assertEquals(401L, body.getLong("selectedOptionId"));
    }

    @Test
    public void submitTestAttemptSendsPostWithBearer() throws Exception {
        enqueueOk("{\"attemptId\":900,\"testId\":55,\"attemptNo\":1,\"totalQuestions\":10,"
                + "\"correctCount\":8,\"wrongCount\":2,\"closedReason\":\"USER_SUBMITTED\","
                + "\"submittedAt\":\"2026-12-04T04:10:00Z\"}");

        ApiCall<TestAttemptRemote> call = api.submitTestAttempt(900L);
        assertTrue(call.isAuthenticated());

        TestAttemptRemote result = call.execute();
        assertNotNull(result);
        assertEquals(8, result.getCorrectCount());
        assertEquals(2, result.getWrongCount());
        assertEquals(80, result.getPercent());
        assertEquals("USER_SUBMITTED", result.getClosedReason());

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/attempts/900/submit", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
    }

    @Test
    public void testAttemptResultSendsGetWithBearer() throws Exception {
        enqueueOk("{\"attemptId\":900,\"testId\":55,\"attemptNo\":1,\"totalQuestions\":4,"
                + "\"correctCount\":3,\"wrongCount\":1,\"closedReason\":\"TIME_EXPIRED\"}");

        ApiCall<TestAttemptRemote> call = api.testAttemptResult(900L);
        assertTrue(call.isAuthenticated());

        TestAttemptRemote result = call.execute();
        assertNotNull(result);
        assertEquals(75, result.getPercent());
        assertEquals("TIME_EXPIRED", result.getClosedReason());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/attempts/900/result", request.getPath());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));
    }

    @Test
    public void myTestAttemptsSendsGetWithPaginationAndBearer() throws Exception {
        enqueueOk("{\"content\":[{\"attemptId\":900,\"testId\":55,\"title\":\"Toán 12\","
                + "\"correctCount\":9,\"totalQuestions\":10,\"submittedAt\":\"2026-12-04T04:10:00Z\"}],"
                + "\"page\":{\"totalElements\":1}}");

        ApiCall<TestPage<TestAttemptMineRemote>> call = api.myTestAttempts(0, 20);
        assertTrue(call.isAuthenticated());

        TestPage<TestAttemptMineRemote> page = call.execute();
        assertNotNull(page);
        assertEquals(1L, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        TestAttemptMineRemote item = page.getContent().get(0);
        assertEquals(900L, item.getAttemptId());
        assertEquals(55L, item.getTestId());
        assertEquals("Toán 12", item.getTitle());
        assertEquals(90, item.getPercent());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        HttpUrl url = request.getRequestUrl();
        assertNotNull(url);
        assertEquals("/api/v1/attempts/mine", url.encodedPath());
        assertEquals("0", url.queryParameter("page"));
        assertEquals("20", url.queryParameter("size"));
    }

    @Test
    public void reviewTestAttemptSendsFilterWrongWithBearer() throws Exception {
        enqueueOk("{\"attemptId\":900,\"testId\":55,\"totalQuestions\":10,\"correctCount\":8,"
                + "\"wrongCount\":2,\"questions\":[{\"questionId\":202,\"questionOrder\":2,"
                + "\"content\":\"Câu sai\",\"selectedOptionId\":402,\"correct\":false,"
                + "\"options\":[{\"id\":401,\"optionOrder\":1,\"content\":\"Đúng\",\"selected\":false,\"correct\":true},"
                + "{\"id\":402,\"optionOrder\":2,\"content\":\"Sai\",\"selected\":true,\"correct\":false}]}]}");

        ApiCall<TestReviewRemote> call = api.reviewTestAttempt(900L, "wrong");
        assertTrue(call.isAuthenticated());

        TestReviewRemote review = call.execute();
        assertNotNull(review);
        assertEquals(900L, review.getAttemptId());
        assertEquals(2, review.getWrongCount());
        assertEquals(1, review.getQuestions().size());
        TestReviewRemote.Question q = review.getQuestions().get(0);
        assertEquals(Long.valueOf(402L), q.getSelectedOptionId());
        assertFalse(q.isCorrect());
        assertTrue(q.getOptions().get(0).isCorrect());
        assertFalse(q.getOptions().get(0).isSelected());
        assertTrue(q.getOptions().get(1).isSelected());

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("Bearer token-1", request.getHeader("Authorization"));

        HttpUrl url = request.getRequestUrl();
        assertNotNull(url);
        assertEquals("/api/v1/attempts/900/review", url.encodedPath());
        assertEquals("wrong", url.queryParameter("filter"));
    }

    // ----------------------------------------- ApiClient.isPublicPath routing

    @Test
    public void authInterceptorDistinguishesPublicTestPathsFromProtectedTestAndAttemptPaths() throws Exception {
        // Even with an active token in TokenStore, public/tests* must NOT receive Authorization,
        // while /tests* and /attempts* MUST receive Authorization: Bearer token-1.
        tokenStore.accessToken = "secret-access-token";

        enqueueOk("{\"content\":[],\"totalElements\":0}");
        enqueueOk("{\"id\":1,\"questions\":[]}");
        enqueueOk("{\"id\":1,\"code\":\"XYZ\",\"questions\":[]}");
        enqueueOk("{\"content\":[],\"totalElements\":0}");
        enqueueOk("{\"attemptId\":5,\"testId\":1}");

        client.rawApi().publicTests(null, 0, 10).execute();
        client.rawApi().publicTest(1L).execute();
        client.rawApi().publicTestByCode("XYZ").execute();
        client.rawApi().myTests(null, 0, 10).execute();
        client.rawApi().testAttemptResult(5L).execute();

        RecordedRequest r1 = server.takeRequest();
        assertEquals("/api/v1/public/tests?page=0&size=10", r1.getPath());
        assertNull(r1.getHeader("Authorization"));

        RecordedRequest r2 = server.takeRequest();
        assertEquals("/api/v1/public/tests/1", r2.getPath());
        assertNull(r2.getHeader("Authorization"));

        RecordedRequest r3 = server.takeRequest();
        assertEquals("/api/v1/public/tests/code/XYZ", r3.getPath());
        assertNull(r3.getHeader("Authorization"));

        RecordedRequest r4 = server.takeRequest();
        assertEquals("/api/v1/tests/mine?page=0&size=10", r4.getPath());
        assertEquals("Bearer secret-access-token", r4.getHeader("Authorization"));

        RecordedRequest r5 = server.takeRequest();
        assertEquals("/api/v1/attempts/5/result", r5.getPath());
        assertEquals("Bearer secret-access-token", r5.getHeader("Authorization"));
    }

    // ------------------------------------------- request body serialization

    @Test
    public void requestBodiesSerializeExpectedFieldsAndOmitNulls() throws Exception {
        Gson gson = GsonFactory.get();

        CreateTestBody createBody = new CreateTestBody("Kiểm tra", "Nội dung", 600);
        JSONObject createJson = new JSONObject(gson.toJson(createBody));
        assertEquals("Kiểm tra", createJson.getString("title"));
        assertEquals("Nội dung", createJson.getString("description"));
        assertEquals(600, createJson.getInt("durationSeconds"));

        UpdateTestBody partialDuration = new UpdateTestBody(null, null, 1500);
        JSONObject partialJson = new JSONObject(gson.toJson(partialDuration));
        assertFalse(partialJson.has("title"));
        assertFalse(partialJson.has("description"));
        assertEquals(1500, partialJson.getInt("durationSeconds"));

        UpdateTestBody partialDesc = new UpdateTestBody(null, "Mới", null);
        JSONObject partialDescJson = new JSONObject(gson.toJson(partialDesc));
        assertFalse(partialDescJson.has("title"));
        assertEquals("Mới", partialDescJson.getString("description"));
        assertFalse(partialDescJson.has("durationSeconds"));

        SaveAnswerBody answerBody = new SaveAnswerBody(11L, 22L);
        JSONObject answerJson = new JSONObject(gson.toJson(answerBody));
        assertEquals(11L, answerJson.getLong("questionId"));
        assertEquals(22L, answerJson.getLong("selectedOptionId"));
    }

    @Test
    public void bulkQuestionsBodyEnforcesValidationInvariants() {
        BulkQuestionsBody empty = new BulkQuestionsBody();
        assertTrue(empty.isEmpty());
        assertEquals(0, empty.size());
        assertThrows(IllegalStateException.class, empty::validateNonEmpty);

        // Blank question content
        assertThrows(IllegalArgumentException.class, () ->
                new BulkQuestionsBody().add("   ", Arrays.asList("A", "B"), 0));

        // Fewer than 2 options
        assertThrows(IllegalArgumentException.class, () ->
                new BulkQuestionsBody().add("Q1", Collections.singletonList("Only one"), 0));

        // Blank option content
        assertThrows(IllegalArgumentException.class, () ->
                new BulkQuestionsBody().add("Q1", Arrays.asList("A", " "), 0));

        // Negative or out-of-bounds correctIndex
        assertThrows(IllegalArgumentException.class, () ->
                new BulkQuestionsBody().add("Q1", Arrays.asList("A", "B"), -1));
        assertThrows(IllegalArgumentException.class, () ->
                new BulkQuestionsBody().add("Q1", Arrays.asList("A", "B"), 2));

        // Valid body builds exactly 1 correct option per question
        BulkQuestionsBody valid = new BulkQuestionsBody()
                .add("Q1", Arrays.asList("A", "B", "C", "D"), 2);
        valid.validateNonEmpty();
        assertFalse(valid.isEmpty());
        assertEquals(1, valid.size());
        List<BulkQuestionsBody.Option> options = valid.getQuestions().get(0).getOptions();
        assertEquals(4, options.size());
        assertFalse(options.get(0).isCorrect());
        assertFalse(options.get(1).isCorrect());
        assertTrue(options.get(2).isCorrect());
        assertFalse(options.get(3).isCorrect());
    }

    // ----------------------------------------- response DTO deserialization

    @Test
    public void testPageSupportsBothRootAndNestedTotalElements() {
        Gson gson = GsonFactory.get();
        Type pageType = new TypeToken<TestPage<TestSummaryRemote>>() {}.getType();

        TestPage<TestSummaryRemote> rootPage = gson.fromJson(
                "{\"content\":[{\"id\":1,\"title\":\"A\"}],\"totalElements\":12}",
                pageType
        );
        assertNotNull(rootPage);
        assertEquals(12L, rootPage.getTotalElements());
        assertEquals(1, rootPage.getContent().size());

        TestPage<TestSummaryRemote> nestedPage = gson.fromJson(
                "{\"content\":[{\"id\":2,\"title\":\"B\"}],\"page\":{\"totalElements\":25}}",
                pageType
        );
        assertNotNull(nestedPage);
        assertEquals(25L, nestedPage.getTotalElements());
        assertNotNull(nestedPage.getPage());
        assertEquals(25L, nestedPage.getPage().getTotalElements());

        TestPage<TestSummaryRemote> emptyPage = gson.fromJson("{}", pageType);
        assertNotNull(emptyPage);
        assertNotNull(emptyPage.getContent());
        assertTrue(emptyPage.getContent().isEmpty());
        assertEquals(0L, emptyPage.getTotalElements());
    }

    @Test
    public void responseDtosProvideNullSafeDefaultsAndDerivedCalculations() {
        Gson gson = GsonFactory.get();

        TestSummaryRemote summary = gson.fromJson("{\"id\":9,\"durationSeconds\":300,\"questionCount\":5}",
                TestSummaryRemote.class);
        assertNotNull(summary);
        assertEquals(9L, summary.getId());
        assertEquals("", summary.getCode());
        assertEquals("", summary.getTitle());
        assertEquals("", summary.getDescription());
        assertNull(summary.getStatus());

        TestDetailRemote detail = gson.fromJson("{\"id\":9,\"questions\":[{\"id\":1,\"questionOrder\":1}]}",
                TestDetailRemote.class);
        assertNotNull(detail);
        assertEquals("", detail.getTitle());
        assertEquals(1, detail.getQuestions().size());
        assertEquals("", detail.getQuestions().get(0).getContent());
        assertTrue(detail.getQuestions().get(0).getOptions().isEmpty());

        OwnerQuestionRemote ownerQ = gson.fromJson(
                "{\"id\":1,\"options\":[{\"id\":2,\"correct\":null},{\"id\":3,\"correct\":true}]}",
                OwnerQuestionRemote.class
        );
        assertNotNull(ownerQ);
        assertNull(ownerQ.getOptions().get(0).getCorrect());
        assertFalse(ownerQ.getOptions().get(0).isCorrect());
        assertTrue(ownerQ.getOptions().get(1).isCorrect());

        TestAttemptRemote zeroAttempt = gson.fromJson(
                "{\"attemptId\":1,\"testId\":2,\"totalQuestions\":0,\"correctCount\":0}",
                TestAttemptRemote.class
        );
        assertNotNull(zeroAttempt);
        assertEquals(0, zeroAttempt.getPercent());

        TestAttemptMineRemote mine = gson.fromJson(
                "{\"attemptId\":1,\"testId\":2,\"correctCount\":2,\"totalQuestions\":3}",
                TestAttemptMineRemote.class
        );
        assertNotNull(mine);
        assertEquals("", mine.getTitle());
        assertEquals(67, mine.getPercent());

        TestReviewRemote review = gson.fromJson(
                "{\"attemptId\":1,\"testId\":2,\"questions\":[{\"questionId\":3,\"selectedOptionId\":null,\"correct\":null}]}",
                TestReviewRemote.class
        );
        assertNotNull(review);
        assertEquals(1, review.getQuestions().size());
        assertNull(review.getQuestions().get(0).getSelectedOptionId());
        assertFalse(review.getQuestions().get(0).isCorrect());
        assertTrue(review.getQuestions().get(0).getOptions().isEmpty());
    }

    // --------------------------------------------------------------- helpers

    private void enqueueOk(String dataJson) {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":" + dataJson + "}"));
    }
}
