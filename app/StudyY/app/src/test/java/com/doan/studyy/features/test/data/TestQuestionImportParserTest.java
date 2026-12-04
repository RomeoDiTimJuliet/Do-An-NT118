package com.doan.studyy.features.test.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.TokenStore;
import com.doan.studyy.core.network.body.BulkQuestionsBody;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.OwnerQuestionRemote;
import com.doan.studyy.features.test.TestDbTestSupport;
import com.doan.studyy.features.test.data.model.Question;
import com.doan.studyy.features.test.data.model.TestEnterManual;
import com.doan.studyy.features.test.data.model.TestNavArgs;
import com.doan.studyy.features.test.viewmodel.TestEnterManualViewModel;

import org.junit.After;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Unit tests for {@link TestQuestionImportParser} and the strict DRAFT-only
 * authoring contract in {@link TestEnterManualRepository} and {@link TestEnterManualViewModel}.
 */
public class TestQuestionImportParserTest {

    @After
    public void tearDown() throws Exception {
        ApiClient.clearForTest();
        TestDbTestSupport.clearStubDb();
        TestDbTestSupport.clearSyncArchExecutor();
    }

    // -------------------------------------------------------- CSV / TSV / TXT

    @Test
    public void parseCsvTextHandlesHeadersQuotesBomAndSkippedInvalidRows() {
        String csv = "\uFEFFCâu hỏi,A,B,C,D,Đáp án\n"
                + "\"1 + 1, bằng mấy?\",1,2,3,4,B\n"
                + "Thủ đô Việt Nam?,Hà Nội,Huế,Đà Nẵng,Cần Thơ,1\n"
                + "Hai đáp án?,Đúng,Sai,A\n"
                + "Ba đáp án?,X,Y,Z,Z\n"
                + "Thiếu cột,chỉ 2 cột\n"
                + ",A,B,C,D,A\n"
                + "Sai đáp án ngoài phạm vi,Đúng,Sai,C\n"
                + "Có D nhưng trống C,A,B,,D,A\n";

        TestQuestionImportParser.ParseResult result = TestQuestionImportParser.parseCsvText(csv);

        assertEquals("CSV", result.getFormat());
        assertEquals(4, result.getQuestions().size());
        assertEquals(4, result.getSkippedRows());

        TestEnterManual q0 = result.getQuestions().get(0);
        assertEquals("1 + 1, bằng mấy?", q0.getQuestionTitle());
        assertEquals("2", q0.getChoiceB());
        assertEquals("B", q0.getCorrectAnswer());

        TestEnterManual q1 = result.getQuestions().get(1);
        assertEquals("A", q1.getCorrectAnswer());

        TestEnterManual q2 = result.getQuestions().get(2);
        assertEquals("Đúng", q2.getChoiceA());
        assertEquals("Sai", q2.getChoiceB());
        assertEquals("", q2.getChoiceC());
        assertEquals("", q2.getChoiceD());
        assertEquals("A", q2.getCorrectAnswer());

        TestEnterManual q3 = result.getQuestions().get(3);
        assertEquals("C", q3.getCorrectAnswer());
    }

    @Test
    public void parseSupportsTsvAndSemicolonDelimitedBytes() throws Exception {
        String tsv = "Câu hỏi\tA\tB\tC\tD\tĐáp án\n"
                + "2 x 3 = ?\t5\t6\t7\t8\tB\n";

        TestQuestionImportParser.ParseResult tsvResult = TestQuestionImportParser.parse(
                tsv.getBytes(StandardCharsets.UTF_8), "math.tsv"
        );
        assertEquals(1, tsvResult.getQuestions().size());
        assertEquals("6", tsvResult.getQuestions().get(0).getChoiceB());
        assertEquals("B", tsvResult.getQuestions().get(0).getCorrectAnswer());

        String semi = "Question;A;B;Answer\n"
                + "Sun rises in?;East;West;A\n";
        TestQuestionImportParser.ParseResult txtTable = TestQuestionImportParser.parse(
                semi.getBytes(StandardCharsets.UTF_8), "notes.txt"
        );
        assertEquals("TXT_TABLE", txtTable.getFormat());
        assertEquals(1, txtTable.getQuestions().size());
        assertEquals("East", txtTable.getQuestions().get(0).getChoiceA());
    }

    @Test
    public void parsePlainTextParsesNumberedBlocksInlineMarkersAndSkipsInvalidBlocks() {
        String text = "Câu 1: Nước sôi ở bao nhiêu độ C?\n"
                + "A. 50\n"
                + "*B. 100\n"
                + "C. 80\n"
                + "D. 120\n\n"
                + "Question 2. Hành tinh gần Mặt Trời nhất?\n"
                + "A) Sao Kim\n"
                + "B) Sao Thủy (đúng)\n"
                + "C) Trái Đất\n"
                + "D) Sao Hỏa\n\n"
                + "3. Công thức nước là gì?\n"
                + "A: CO2\n"
                + "B: H2O\n"
                + "Đáp án: B\n\n"
                + "Câu 4: Câu hỏi thiếu đáp án đúng\n"
                + "A. X\n"
                + "B. Y\n";

        TestQuestionImportParser.ParseResult result = TestQuestionImportParser.parsePlainText(text);

        assertEquals("TEXT", result.getFormat());
        assertEquals(3, result.getQuestions().size());
        assertEquals(1, result.getSkippedRows());

        assertEquals("Nước sôi ở bao nhiêu độ C?", result.getQuestions().get(0).getQuestionTitle());
        assertEquals("B", result.getQuestions().get(0).getCorrectAnswer());

        assertEquals("Sao Thủy", result.getQuestions().get(1).getChoiceB());
        assertEquals("B", result.getQuestions().get(1).getCorrectAnswer());

        assertEquals("H2O", result.getQuestions().get(2).getChoiceB());
        assertEquals("B", result.getQuestions().get(2).getCorrectAnswer());
    }

    @Test
    public void parseEmptyAndNullTextReturnsEmptyResult() {
        TestQuestionImportParser.ParseResult emptyCsv = TestQuestionImportParser.parseCsvText("   ");
        assertTrue(emptyCsv.isEmpty());
        assertEquals(0, emptyCsv.getSkippedRows());

        TestQuestionImportParser.ParseResult nullText = TestQuestionImportParser.parsePlainText(null);
        assertTrue(nullText.isEmpty());
        assertEquals(0, nullText.getSkippedRows());
    }

    // ------------------------------------------------------------ XLSX & DOCX

    @Test
    public void parseXlsxReadsSharedStringsAndInlineCells() throws Exception {
        String sharedStrings = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<si><t>Câu hỏi</t></si>"
                + "<si><t>A</t></si>"
                + "<si><t>B</t></si>"
                + "<si><t>Đáp án</t></si>"
                + "<si><t>Java chạy trên?</t></si>"
                + "<si><t>JVM</t></si>"
                + "<si><t>CLR</t></si>"
                + "</sst>";
        String sheet1 = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<sheetData>"
                + "<row r=\"1\">"
                + "<c r=\"A1\" t=\"s\"><v>0</v></c>"
                + "<c r=\"B1\" t=\"s\"><v>1</v></c>"
                + "<c r=\"C1\" t=\"s\"><v>2</v></c>"
                + "<c r=\"D1\" t=\"s\"><v>3</v></c>"
                + "</row>"
                + "<row r=\"2\">"
                + "<c r=\"A2\" t=\"s\"><v>4</v></c>"
                + "<c r=\"B2\" t=\"s\"><v>5</v></c>"
                + "<c r=\"C2\" t=\"s\"><v>6</v></c>"
                + "<c r=\"D2\" t=\"inlineStr\"><is><t>A</t></is></c>"
                + "</row>"
                + "</sheetData></worksheet>";

        byte[] xlsxBytes = buildZip(
                "xl/sharedStrings.xml", sharedStrings,
                "xl/worksheets/sheet1.xml", sheet1
        );

        TestQuestionImportParser.ParseResult result = TestQuestionImportParser.parse(xlsxBytes, "quiz.xlsx");
        assertEquals("XLSX", result.getFormat());
        assertEquals(1, result.getQuestions().size());
        assertEquals("Java chạy trên?", result.getQuestions().get(0).getQuestionTitle());
        assertEquals("JVM", result.getQuestions().get(0).getChoiceA());
        assertEquals("A", result.getQuestions().get(0).getCorrectAnswer());
    }

    @Test
    public void parseDocxExtractsParagraphQuestions() throws Exception {
        String docXml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">"
                + "<w:body>"
                + "<w:p><w:r><w:t>Câu 1: Thủ đô Nhật Bản?</w:t></w:r></w:p>"
                + "<w:p><w:r><w:t>A. Osaka</w:t></w:r></w:p>"
                + "<w:p><w:r><w:t>B. Tokyo</w:t></w:r></w:p>"
                + "<w:p><w:r><w:t>Đáp án: B</w:t></w:r></w:p>"
                + "</w:body></w:document>";

        byte[] docxBytes = buildZip("word/document.xml", docXml);

        TestQuestionImportParser.ParseResult result = TestQuestionImportParser.parse(docxBytes, "exam.docx");
        assertEquals("DOCX", result.getFormat());
        assertEquals(1, result.getQuestions().size());
        assertEquals("Thủ đô Nhật Bản?", result.getQuestions().get(0).getQuestionTitle());
        assertEquals("Tokyo", result.getQuestions().get(0).getChoiceB());
        assertEquals("B", result.getQuestions().get(0).getCorrectAnswer());
    }

    // ----------------------------------------- BulkQuestionsBody & Preview

    @Test
    public void toBulkQuestionsBodyBuildsValidQuestionsAndSkipsIncompleteItems() {
        TestEnterManual validTwoOptions = new TestEnterManual();
        validTwoOptions.setQuestionTitle("  2 + 2 = ?  ");
        validTwoOptions.setChoiceA("3");
        validTwoOptions.setChoiceB("4");
        validTwoOptions.setCorrectAnswer("b");

        TestEnterManual invalidNoOptions = new TestEnterManual();
        invalidNoOptions.setQuestionTitle("Empty opts");
        invalidNoOptions.setChoiceA("Only A");
        invalidNoOptions.setCorrectAnswer("A");

        TestEnterManual invalidBlankTitle = new TestEnterManual();
        invalidBlankTitle.setQuestionTitle("   ");
        invalidBlankTitle.setChoiceA("A");
        invalidBlankTitle.setChoiceB("B");
        invalidBlankTitle.setCorrectAnswer("A");

        List<TestEnterManual> items = new ArrayList<>();
        items.add(validTwoOptions);
        items.add(invalidNoOptions);
        items.add(invalidBlankTitle);
        items.add(null);

        BulkQuestionsBody body = TestQuestionImportParser.toBulkQuestionsBody(items);
        body.validateNonEmpty();
        assertEquals(1, body.size());
        BulkQuestionsBody.Question q = body.getQuestions().get(0);
        assertEquals("2 + 2 = ?", q.getContent());
        assertEquals(2, q.getOptions().size());
        assertFalse(q.getOptions().get(0).isCorrect());
        assertTrue(q.getOptions().get(1).isCorrect());
    }

    @Test
    public void formatPreviewFormatsItemsAndTruncatesAfterTwenty() {
        assertEquals("", TestQuestionImportParser.formatPreview(Collections.emptyList()));

        List<TestEnterManual> many = new ArrayList<>();
        for (int i = 1; i <= 22; i++) {
            TestEnterManual item = new TestEnterManual();
            item.setQuestionTitle("Q" + i);
            item.setChoiceA("OptA");
            item.setChoiceB("OptB");
            item.setCorrectAnswer("A");
            many.add(item);
        }

        String preview = TestQuestionImportParser.formatPreview(many);
        assertTrue(preview.contains("Câu 1: Q1"));
        assertTrue(preview.contains("A. OptA"));
        assertTrue(preview.contains("B. OptB"));
        assertTrue(preview.contains("Đáp án đúng: A"));
        assertTrue(preview.contains("Câu 20: Q20"));
        assertFalse(preview.contains("Câu 21: Q21"));
        assertTrue(preview.contains("... và 2 câu hỏi khác"));
    }

    // ----------------------------- TestEnterManual strict DRAFT-only contract

    @Test
    public void testEnterManualDraftBulkUploadNeverCallsPublishEndpoint() throws Exception {
        MockWebServer server = new MockWebServer();
        server.start();
        try {
            InMemoryTokenStore tokenStore = new InMemoryTokenStore();
            tokenStore.accessToken = "draft-token";
            ApiClient.installForTest(server.url("/api/v1/"), tokenStore);

            server.enqueue(new MockResponse()
                    .setResponseCode(200)
                    .setBody("{\"success\":true,\"message\":\"ok\",\"data\":["
                            + "{\"id\":301,\"questionOrder\":1,\"content\":\"Q1\","
                            + "\"options\":[{\"id\":1,\"optionOrder\":1,\"content\":\"A\",\"correct\":true},"
                            + "{\"id\":2,\"optionOrder\":2,\"content\":\"B\",\"correct\":false}]}"
                            + "]}"));

            TestEnterManual item = new TestEnterManual();
            item.setQuestionTitle("Q1");
            item.setChoiceA("A");
            item.setChoiceB("B");
            item.setCorrectAnswer("A");

            TestEnterManualRepository repo = new TestEnterManualRepository();
            List<OwnerQuestionRemote> saved = repo.addQuestionsBulkDraft(55L, Collections.singletonList(item))
                    .execute();

            assertNotNull(saved);
            assertEquals(1, saved.size());
            assertEquals(301L, saved.get(0).getId());
            assertEquals(1, server.getRequestCount());

            RecordedRequest req = server.takeRequest();
            assertEquals("POST", req.getMethod());
            assertEquals("/api/v1/tests/55/questions/bulk", req.getPath());
            assertEquals("Bearer draft-token", req.getHeader("Authorization"));

            List<Question> mapped = TestEnterManualRepository.toQuestionList(Collections.singletonList(item));
            assertEquals(1, mapped.size());
            assertEquals(0, mapped.get(0).getCorrectOption());
        } finally {
            server.shutdown();
        }
    }

    @Test
    public void testEnterManualComponentsExposeAndInvokeNoPublishMethods() throws Exception {
        for (Method m : TestEnterManualRepository.class.getDeclaredMethods()) {
            assertFalse("TestEnterManualRepository must not declare publish methods: " + m.getName(),
                    m.getName().toLowerCase(Locale.ROOT).contains("publish"));
        }
        for (Method m : TestEnterManualViewModel.class.getDeclaredMethods()) {
            assertFalse("TestEnterManualViewModel must not declare publish methods: " + m.getName(),
                    m.getName().toLowerCase(Locale.ROOT).contains("publish"));
        }

        String[] files = {
                "src/main/java/com/doan/studyy/features/test/data/TestEnterManualRepository.java",
                "src/main/java/com/doan/studyy/features/test/viewmodel/TestEnterManualViewModel.java",
                "src/main/java/com/doan/studyy/features/test/ui/TestEnterManualFragment.java"
        };
        for (String relativePath : files) {
            File file = new File(relativePath);
            assertTrue("Missing source file: " + file.getAbsolutePath(), file.isFile());
            String source = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            assertFalse(relativePath + " must not call publishTest", source.contains("publishTest("));
            assertFalse(relativePath + " must not target /publish endpoint", source.contains("/publish\""));
        }
    }

    @Test
    public void testEnterManualViewModelDoubleTapSubmitDoesNotDuplicateLocalDraftQuestions()
            throws Exception {
        TestDbTestSupport.installSyncArchExecutor();
        TestDbTestSupport.FkEnforcingTestDao fakeDao = new TestDbTestSupport.FkEnforcingTestDao();
        TestDbTestSupport.installStubDb(fakeDao);

        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        fakeDao.onGetExamEntered = entered;
        fakeDao.onGetExamGate = release;

        TestEnterManualViewModel vm = new TestEnterManualViewModel(TestDbTestSupport.createStubApplication());

        TestEnterManual q1 = new TestEnterManual();
        q1.setQuestionTitle("Câu nháp 1");
        q1.setChoiceA("A");
        q1.setChoiceB("B");
        q1.setCorrectAnswer("A");

        TestEnterManual q2 = new TestEnterManual();
        q2.setQuestionTitle("Câu nháp 2 (double tap)");
        q2.setChoiceA("A2");
        q2.setChoiceB("B2");
        q2.setCorrectAnswer("B");

        // First tap starts DB staging and holds DB_EXECUTOR inside getExam()
        vm.submitQuestions(0L, Collections.singletonList(q1));
        assertTrue("First submit must be in progress", Boolean.TRUE.equals(vm.getSavingState().getValue()));
        assertTrue("Expected DB_EXECUTOR to enter getExam", entered.await(5, TimeUnit.SECONDS));

        // Second rapid tap while first save is still in flight must be ignored
        vm.submitQuestions(0L, Collections.singletonList(q2));

        // Release DB_EXECUTOR and wait for staging to complete
        fakeDao.onGetExamGate = null;
        fakeDao.onGetExamEntered = null;
        release.countDown();
        TestDbTestSupport.awaitDbExecutor();

        StudyYDb.ExamInformation draft = fakeDao.getExam(TestNavArgs.LOCAL_DRAFT_EID);
        assertNotNull(draft);
        assertEquals("DRAFT", draft.status);
        List<Question> staged = TestRepository.deserializeQuestions(draft.questions);
        assertEquals("Double-tap must not stage duplicate or second batch", 1, staged.size());
        assertEquals("Câu nháp 1", staged.get(0).getContent());
    }

    // ---------------------------------------------------------------- helpers

    private static byte[] buildZip(String... nameContentPairs) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (int i = 0; i < nameContentPairs.length; i += 2) {
                zos.putNextEntry(new ZipEntry(nameContentPairs[i]));
                zos.write(nameContentPairs[i + 1].getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
        }
        return baos.toByteArray();
    }

    private static final class InMemoryTokenStore implements TokenStore {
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
