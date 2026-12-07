package com.example.demo.service;

import com.example.demo.dto.admin.ContentDtos.CardInput;
import com.example.demo.dto.admin.ContentDtos.FlashcardCardView;
import com.example.demo.dto.admin.ContentDtos.FlashcardSetCreate;
import com.example.demo.dto.admin.ContentDtos.FlashcardSetDetail;
import com.example.demo.dto.admin.ContentDtos.FlashcardSetRow;
import com.example.demo.dto.admin.ContentDtos.FlashcardSetUpdate;
import com.example.demo.dto.admin.PageResponse;
import com.example.demo.exception.NotFoundException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Quan tri bo flashcard (schema {@code study}) bang SQL truc tiep. */
@Service
public class AdminFlashcardService {

    private static final String OWNER_NAME =
            "(SELECT trim(concat(u.last_name, ' ', u.first_name)) FROM users u WHERE u.id = s.user_id)";

    private static final String SELECT = "SELECT s.id, s.user_id, " + OWNER_NAME + " AS owner_name, "
            + "s.name, s.description, s.visibility, s.created_at, s.updated_at, "
            + "(SELECT COUNT(*) FROM study.flashcards c WHERE c.set_id = s.id) AS card_count";

    private static final RowMapper<FlashcardSetRow> ROW = (rs, i) -> new FlashcardSetRow(
            rs.getLong("id"), rs.getLong("user_id"), rs.getString("owner_name"),
            rs.getString("name"), rs.getString("description"), rs.getString("visibility"),
            rs.getLong("card_count"), AdminSql.ts(rs, "created_at"), AdminSql.ts(rs, "updated_at"));

    private final JdbcTemplate jdbc;
    private final AdminAuditor auditor;

    public AdminFlashcardService(JdbcTemplate jdbc, AdminAuditor auditor) {
        this.jdbc = jdbc;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
    public PageResponse<FlashcardSetRow> list(String q, int page, int size) {
        var filter = AdminSql.Filter.of("1=1", q, "s.name", "s.description");
        return AdminSql.page(jdbc, SELECT, "study.flashcard_sets s", filter,
                "s.created_at DESC, s.id DESC", page, size, ROW);
    }

    @Transactional(readOnly = true)
    public FlashcardSetDetail get(long id) {
        return new FlashcardSetDetail(row(id), cards(id));
    }

    @Transactional
    public FlashcardSetDetail create(FlashcardSetCreate req, String admin) {
        requireUser(req.userId());
        long id = AdminSql.insert(jdbc,
                "INSERT INTO study.flashcard_sets (user_id, name, description, visibility) VALUES (?, ?, ?, ?)",
                req.userId(), req.name().trim(), AdminSql.blankToNull(req.description()),
                visibility(req.visibility()));
        if (req.cards() != null) {
            int order = 0;
            for (CardInput card : req.cards()) {
                insertCard(id, card, order++);
            }
        }
        auditor.log(admin, "FLASHCARD_SET_CREATED", target(id, req.name()),
                "Chủ sở hữu #" + req.userId());
        return get(id);
    }

    @Transactional
    public FlashcardSetDetail update(long id, FlashcardSetUpdate req, String admin) {
        FlashcardSetRow before = row(id);
        jdbc.update("UPDATE study.flashcard_sets SET name = ?, description = ?, visibility = ?, "
                        + "version = version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
                req.name().trim(), AdminSql.blankToNull(req.description()),
                visibility(req.visibility() == null ? before.visibility() : req.visibility()), id);
        auditor.log(admin, "FLASHCARD_SET_UPDATED", target(id, req.name()), null);
        return get(id);
    }

    @Transactional
    public void delete(long id, String admin) {
        FlashcardSetRow set = row(id);
        String cards = "(SELECT id FROM study.flashcards WHERE set_id = ?)";
        jdbc.update("DELETE FROM study.flashcard_progress WHERE card_id IN " + cards, id);
        jdbc.update("DELETE FROM study.flashcard_images WHERE card_id IN " + cards, id);
        jdbc.update("DELETE FROM study.flashcards WHERE set_id = ?", id);
        jdbc.update("DELETE FROM study.flashcard_study_results WHERE set_id = ?", id);
        jdbc.update("DELETE FROM study.flashcard_sets WHERE id = ?", id);
        auditor.log(admin, "FLASHCARD_SET_DELETED", target(id, set.name()),
                set.cardCount() + " thẻ");
    }

    @Transactional
    public FlashcardSetDetail addCard(long setId, CardInput card, String admin) {
        FlashcardSetRow set = row(setId);
        Integer max = jdbc.queryForObject(
                "SELECT COALESCE(MAX(sort_order), -1) FROM study.flashcards WHERE set_id = ?",
                Integer.class, setId);
        insertCard(setId, card, (max == null ? -1 : max) + 1);
        touch(setId);
        auditor.log(admin, "FLASHCARD_CARD_ADDED", target(setId, set.name()), card.term());
        return get(setId);
    }

    @Transactional
    public FlashcardSetDetail updateCard(long setId, long cardId, CardInput card, String admin) {
        FlashcardSetRow set = row(setId);
        int n = jdbc.update("UPDATE study.flashcards SET term = ?, definition = ?, "
                        + "updated_at = CURRENT_TIMESTAMP WHERE id = ? AND set_id = ?",
                card.term().trim(), card.definition().trim(), cardId, setId);
        if (n == 0) {
            throw new NotFoundException("Không tìm thấy thẻ");
        }
        touch(setId);
        auditor.log(admin, "FLASHCARD_CARD_UPDATED", target(setId, set.name()), "Thẻ #" + cardId);
        return get(setId);
    }

    @Transactional
    public FlashcardSetDetail removeCard(long setId, long cardId, String admin) {
        FlashcardSetRow set = row(setId);
        Integer exists = jdbc.queryForObject(
                "SELECT COUNT(*) FROM study.flashcards WHERE id = ? AND set_id = ?",
                Integer.class, cardId, setId);
        if (exists == null || exists == 0) {
            throw new NotFoundException("Không tìm thấy thẻ");
        }
        jdbc.update("DELETE FROM study.flashcard_progress WHERE card_id = ?", cardId);
        jdbc.update("DELETE FROM study.flashcard_images WHERE card_id = ?", cardId);
        jdbc.update("DELETE FROM study.flashcards WHERE id = ?", cardId);
        touch(setId);
        auditor.log(admin, "FLASHCARD_CARD_REMOVED", target(setId, set.name()), "Thẻ #" + cardId);
        return get(setId);
    }

    // ------------------------------------------------------------------

    private FlashcardSetRow row(long id) {
        List<FlashcardSetRow> rows = jdbc.query(
                SELECT + " FROM study.flashcard_sets s WHERE s.id = ?", ROW, id);
        if (rows.isEmpty()) {
            throw new NotFoundException("Không tìm thấy bộ flashcard");
        }
        return rows.get(0);
    }

    private List<FlashcardCardView> cards(long setId) {
        return jdbc.query("SELECT id, term, definition, sort_order FROM study.flashcards "
                        + "WHERE set_id = ? ORDER BY sort_order, id",
                (rs, i) -> new FlashcardCardView(rs.getLong("id"), rs.getString("term"),
                        rs.getString("definition"), rs.getInt("sort_order")), setId);
    }

    private void insertCard(long setId, CardInput card, int order) {
        jdbc.update("INSERT INTO study.flashcards (set_id, term, definition, sort_order) VALUES (?, ?, ?, ?)",
                setId, card.term().trim(), card.definition().trim(), order);
    }

    private void touch(long setId) {
        jdbc.update("UPDATE study.flashcard_sets SET version = version + 1, "
                + "updated_at = CURRENT_TIMESTAMP WHERE id = ?", setId);
    }

    private void requireUser(long userId) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE id = ?", Integer.class, userId);
        if (n == null || n == 0) {
            throw new IllegalArgumentException("Không có người dùng #" + userId);
        }
    }

    private static String visibility(String value) {
        String v = value == null || value.isBlank() ? "PUBLIC" : value.trim().toUpperCase();
        if (!v.equals("PUBLIC") && !v.equals("PRIVATE")) {
            throw new IllegalArgumentException("Chế độ hiển thị chỉ là PUBLIC hoặc PRIVATE");
        }
        return v;
    }

    private static String target(long id, String name) {
        return "Flashcard #" + id + " \"" + name.trim() + "\"";
    }
}
