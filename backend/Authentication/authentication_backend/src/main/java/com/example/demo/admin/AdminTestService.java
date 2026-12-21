package com.example.demo.admin;

import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.admin.AdminContentDTO.OptionInput;
import com.example.demo.admin.AdminContentDTO.OptionView;
import com.example.demo.admin.AdminContentDTO.QuestionCreate;
import com.example.demo.admin.AdminContentDTO.QuestionUpdate;
import com.example.demo.admin.AdminContentDTO.QuestionView;
import com.example.demo.admin.AdminContentDTO.TestCreate;
import com.example.demo.admin.AdminContentDTO.TestDetail;
import com.example.demo.admin.AdminContentDTO.TestRow;
import com.example.demo.admin.AdminContentDTO.TestUpdate;
import com.example.demo.common.PageResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Quan tri de kiem tra (schema {@code test}) bang SQL truc tiep. Xoa de la xoa mem
 * ({@code deleted_at}) nhu service goc de giu lich su bai lam.
 */
@Service
public class AdminTestService {

    private static final int SHIFT = 1_000_000;
    private static final int MAX_QUESTIONS = 500;

    private static final String SELECT = "SELECT t.id, t.owner_user_id, "
            + AdminSql.ownerName("t.owner_user_id") + " AS owner_name, "
            + "t.code, t.title, t.description, t.duration_seconds, t.question_count, t.status, "
            + "t.shuffle_questions, t.shuffle_answers, t.show_results, t.published_at, t.created_at, t.updated_at";

    private static final RowMapper<TestRow> ROW = (rs, i) -> new TestRow(
            rs.getLong("id"), rs.getLong("owner_user_id"), rs.getString("owner_name"),
            rs.getString("code"), rs.getString("title"), rs.getString("description"),
            rs.getInt("duration_seconds"), rs.getInt("question_count"), rs.getString("status"),
            rs.getBoolean("shuffle_questions"), rs.getBoolean("shuffle_answers"),
            rs.getBoolean("show_results"), AdminSql.ts(rs, "published_at"),
            AdminSql.ts(rs, "created_at"), AdminSql.ts(rs, "updated_at"));

    private final JdbcTemplate jdbc;
    private final AdminAuditor auditor;

    public AdminTestService(JdbcTemplate jdbc, AdminAuditor auditor) {
        this.jdbc = jdbc;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
    public PageResponse<TestRow> list(String q, int page, int size) {
        var filter = AdminSql.Filter.of("t.deleted_at IS NULL", q, "t.title", "t.code", "t.description");
        return AdminSql.page(jdbc, SELECT, "test.tests t", filter,
                "t.created_at DESC, t.id DESC", page, size, ROW);
    }

    @Transactional(readOnly = true)
    public TestDetail get(long id) {
        return new TestDetail(row(id), questions(id));
    }

    @Transactional
    public TestDetail create(TestCreate req, String admin) {
        long owner = AdminSql.resolveOwner(jdbc, req.ownerUserId());
        String code = newCode();
        long id = AdminSql.insert(jdbc,
                "INSERT INTO test.tests (owner_user_id, code, title, description, duration_seconds, "
                        + "question_count, status, shuffle_questions, shuffle_answers, show_results) "
                        + "VALUES (?, ?, ?, ?, ?, 0, 'DRAFT', ?, ?, ?)",
                owner, code, req.title().trim(), req.description().trim(),
                req.durationSeconds(), flag(req.shuffleQuestions(), false),
                flag(req.shuffleAnswers(), false), flag(req.showResults(), true));
        auditor.log(admin, "TEST_CREATED", target(id, req.title()),
                "Mã " + code + (owner == AdminSql.OFFICIAL_USER_ID ? " · " + AdminSql.OFFICIAL_NAME : ""));
        return get(id);
    }

    @Transactional
    public TestDetail update(long id, TestUpdate req, String admin) {
        TestRow before = row(id);
        String status = req.status() == null || req.status().isBlank()
                ? before.status() : req.status().trim().toUpperCase();
        if (!status.equals("DRAFT") && !status.equals("PUBLISHED")) {
            throw new IllegalArgumentException("Trạng thái chỉ là DRAFT hoặc PUBLISHED");
        }
        if (status.equals("PUBLISHED")) {
            validateForPublish(id);
        }
        jdbc.update("UPDATE test.tests SET title = ?, description = ?, duration_seconds = ?, "
                        + "shuffle_questions = ?, shuffle_answers = ?, show_results = ?, status = ?, "
                        + "published_at = " + (status.equals("PUBLISHED")
                        ? "COALESCE(published_at, CURRENT_TIMESTAMP)" : "NULL")
                        + ", version = version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                req.title().trim(), req.description().trim(), req.durationSeconds(),
                flag(req.shuffleQuestions(), before.shuffleQuestions()),
                flag(req.shuffleAnswers(), before.shuffleAnswers()),
                flag(req.showResults(), before.showResults()), status, id);
        auditor.log(admin, "TEST_UPDATED", target(id, req.title()),
                before.status().equals(status) ? null : before.status() + " → " + status);
        return get(id);
    }

    @Transactional
    public void delete(long id, String admin) {
        TestRow test = row(id);
        jdbc.update("UPDATE test.tests SET deleted_at = CURRENT_TIMESTAMP, "
                + "updated_at = CURRENT_TIMESTAMP WHERE id = ?", id);
        auditor.log(admin, "TEST_DELETED", target(id, test.title()), test.questionCount() + " câu hỏi");
    }

    @Transactional
    public TestDetail addQuestion(long testId, QuestionCreate req, String admin) {
        return addQuestions(testId, List.of(req), admin);
    }

    /** Them nhieu cau hoi mot lan: mot cau sai thi khong cau nao duoc luu. */
    @Transactional
    public TestDetail addQuestions(long testId, List<QuestionCreate> questions, String admin) {
        TestRow test = row(testId);
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM test.test_questions WHERE test_id = ?", Integer.class, testId);
        if ((count == null ? 0 : count) + questions.size() > MAX_QUESTIONS) {
            throw new IllegalArgumentException("Mỗi đề tối đa " + MAX_QUESTIONS + " câu hỏi");
        }
        Integer max = jdbc.queryForObject(
                "SELECT COALESCE(MAX(question_order), 0) FROM test.test_questions WHERE test_id = ?",
                Integer.class, testId);
        int order = max == null ? 0 : max;
        long lastId = 0;
        int n = 0;
        for (QuestionCreate req : questions) {
            n++;
            try {
                checkOptions(req.options());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Câu " + n + ": " + e.getMessage());
            }
            lastId = AdminSql.insert(jdbc,
                    "INSERT INTO test.test_questions (test_id, question_order, content) VALUES (?, ?, ?)",
                    testId, ++order, req.content().trim());
            insertOptions(lastId, req.options());
        }
        refreshCount(testId);
        revalidateIfPublished(test);
        auditor.log(admin, "TEST_QUESTION_ADDED", target(testId, test.title()),
                questions.size() == 1 ? "Câu #" + lastId : questions.size() + " câu");
        return get(testId);
    }

    @Transactional
    public TestDetail updateQuestion(long testId, long questionId, QuestionUpdate req, String admin) {
        TestRow test = row(testId);
        requireQuestion(testId, questionId);
        if (req.options() != null) {
            checkOptions(req.options());
            if (hasAnswers(questionId)) {
                throw new IllegalArgumentException(
                        "Câu hỏi đã có bài làm, chỉ sửa được nội dung, không đổi được đáp án");
            }
            jdbc.update("DELETE FROM test.test_question_options WHERE question_id = ?", questionId);
            insertOptions(questionId, req.options());
        }
        jdbc.update("UPDATE test.test_questions SET content = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                req.content().trim(), questionId);
        revalidateIfPublished(test);
        auditor.log(admin, "TEST_QUESTION_UPDATED", target(testId, test.title()), "Câu #" + questionId);
        return get(testId);
    }

    @Transactional
    public TestDetail removeQuestion(long testId, long questionId, String admin) {
        TestRow test = row(testId);
        Integer order = requireQuestion(testId, questionId);
        if (hasAnswers(questionId)) {
            throw new IllegalArgumentException("Câu hỏi đã có bài làm, không thể xóa");
        }
        jdbc.update("DELETE FROM test.test_question_options WHERE question_id = ?", questionId);
        jdbc.update("DELETE FROM test.test_questions WHERE id = ?", questionId);
        // Dồn thứ tự lại; đi qua một khoảng đệm để không vướng ràng buộc duy nhất giữa chừng.
        jdbc.update("UPDATE test.test_questions SET question_order = question_order + ? "
                + "WHERE test_id = ? AND question_order > ?", SHIFT, testId, order);
        jdbc.update("UPDATE test.test_questions SET question_order = question_order - ? - 1 "
                + "WHERE test_id = ? AND question_order > ?", SHIFT, testId, SHIFT);
        refreshCount(testId);
        revalidateIfPublished(test);
        auditor.log(admin, "TEST_QUESTION_REMOVED", target(testId, test.title()), "Câu #" + questionId);
        return get(testId);
    }

    // ------------------------------------------------------------------

    private TestRow row(long id) {
        List<TestRow> rows = jdbc.query(
                SELECT + " FROM test.tests t WHERE t.id = ? AND t.deleted_at IS NULL", ROW, id);
        if (rows.isEmpty()) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy đề");
        }
        return rows.get(0);
    }

    private List<QuestionView> questions(long testId) {
        List<long[]> ids = new ArrayList<>();
        List<QuestionView> out = new ArrayList<>();
        jdbc.query("SELECT id, question_order, content FROM test.test_questions "
                        + "WHERE test_id = ? ORDER BY question_order",
                rs -> {
                    ids.add(new long[]{rs.getLong("id")});
                    out.add(new QuestionView(rs.getLong("id"), rs.getInt("question_order"),
                            rs.getString("content"), new ArrayList<>()));
                }, testId);
        for (QuestionView q : out) {
            jdbc.query("SELECT id, option_order, content, is_correct FROM test.test_question_options "
                            + "WHERE question_id = ? ORDER BY option_order",
                    rs -> {
                        q.options().add(new OptionView(rs.getLong("id"), rs.getInt("option_order"),
                                rs.getString("content"), rs.getBoolean("is_correct")));
                    }, q.id());
        }
        return out;
    }

    private Integer requireQuestion(long testId, long questionId) {
        List<Integer> order = jdbc.queryForList(
                "SELECT question_order FROM test.test_questions WHERE id = ? AND test_id = ?",
                Integer.class, questionId, testId);
        if (order.isEmpty()) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy câu hỏi");
        }
        return order.get(0);
    }

    private boolean hasAnswers(long questionId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM test.test_attempt_answers WHERE question_id = ?",
                Integer.class, questionId);
        return n != null && n > 0;
    }

    private void insertOptions(long questionId, List<OptionInput> options) {
        int order = 1;
        for (OptionInput option : options) {
            jdbc.update("INSERT INTO test.test_question_options (question_id, option_order, content, is_correct) "
                    + "VALUES (?, ?, ?, ?)", questionId, order++, option.content().trim(), option.correct());
        }
    }

    private static void checkOptions(List<OptionInput> options) {
        long correct = options.stream().filter(OptionInput::correct).count();
        if (correct != 1) {
            throw new IllegalArgumentException("Mỗi câu hỏi phải có đúng 1 đáp án đúng");
        }
    }

    private void refreshCount(long testId) {
        jdbc.update("UPDATE test.tests SET question_count = "
                + "(SELECT COUNT(*) FROM test.test_questions WHERE test_id = ?), "
                + "version = version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = ?", testId, testId);
    }

    private void revalidateIfPublished(TestRow test) {
        if ("PUBLISHED".equals(test.status())) {
            validateForPublish(test.id());
        }
    }

    private void validateForPublish(long testId) {
        List<Long> questions = jdbc.queryForList(
                "SELECT id FROM test.test_questions WHERE test_id = ? ORDER BY question_order",
                Long.class, testId);
        if (questions.isEmpty()) {
            throw new IllegalArgumentException(
                    "Đề đã xuất bản phải có ít nhất một câu hỏi. Chuyển về nháp trước khi xóa hết câu hỏi.");
        }
        for (long q : questions) {
            Integer options = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM test.test_question_options WHERE question_id = ?", Integer.class, q);
            Integer correct = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM test.test_question_options WHERE question_id = ? AND is_correct = TRUE",
                    Integer.class, q);
            if (options == null || options < 2 || correct == null || correct != 1) {
                throw new IllegalArgumentException(
                        "Mỗi câu hỏi phải có ít nhất 2 đáp án và đúng 1 đáp án đúng");
            }
        }
    }

    private String newCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String code = AdminSql.randomCode(8);
            Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM test.tests WHERE code = ?", Integer.class, code);
            if (n != null && n == 0) {
                return code;
            }
        }
        throw new IllegalStateException("Không tạo được mã đề, thử lại");
    }

    private static boolean flag(Boolean value, boolean fallback) {
        return value == null ? fallback : value;
    }

    private static String target(long id, String title) {
        return "Đề #" + id + " \"" + title.trim() + "\"";
    }
}
