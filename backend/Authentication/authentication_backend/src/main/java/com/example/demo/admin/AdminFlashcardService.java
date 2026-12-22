package com.example.demo.admin;

import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.admin.AdminContentDTO.CardInput;
import com.example.demo.admin.AdminContentDTO.FlashcardCardView;
import com.example.demo.admin.AdminContentDTO.FlashcardSetCreate;
import com.example.demo.admin.AdminContentDTO.FlashcardSetDetail;
import com.example.demo.admin.AdminContentDTO.FlashcardSetRow;
import com.example.demo.admin.AdminContentDTO.FlashcardSetUpdate;
import com.example.demo.common.PageResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Quan tri bo flashcard (schema {@code study}) bang SQL truc tiep. */
@Service
public class AdminFlashcardService {

    private static final String OWNER_NAME = AdminSql.ownerName("s.user_id");

    /** Tong thoi gian cho tai anh tu URL trong mot yeu cau (Caddy cat sau 60 giay). */
    private static final long IMAGE_BUDGET_SECONDS = 40;
    private static final int IMAGE_THREADS = 8;
    private static final int MAX_CARDS_PER_SET = 500;

    /** Ket qua tao the: id bo + id cac the moi, theo thu tu dau vao. */
    public record Created(long setId, List<Long> cardIds) {
    }

    private static final String SELECT = "SELECT s.id, s.user_id, " + OWNER_NAME + " AS owner_name, "
            + "s.name, s.description, s.visibility, s.created_at, s.updated_at, "
            + "(SELECT COUNT(*) FROM study.flashcards c WHERE c.set_id = s.id) AS card_count";

    private static final RowMapper<FlashcardSetRow> ROW = (rs, i) -> new FlashcardSetRow(
            rs.getLong("id"), rs.getLong("user_id"), rs.getString("owner_name"),
            rs.getString("name"), rs.getString("description"), rs.getString("visibility"),
            rs.getLong("card_count"), AdminSql.ts(rs, "created_at"), AdminSql.ts(rs, "updated_at"));

    private final JdbcTemplate jdbc;
    private final AdminAuditor auditor;
    private final RemoteImageFetcher fetcher;

    public AdminFlashcardService(JdbcTemplate jdbc, AdminAuditor auditor, RemoteImageFetcher fetcher) {
        this.jdbc = jdbc;
        this.auditor = auditor;
        this.fetcher = fetcher;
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

    /** {@code userId} bo trong = "StudyY Official". Anh (neu co) gan sau bang {@link #attachImages}. */
    @Transactional
    public Created create(FlashcardSetCreate req, String admin) {
        long owner = AdminSql.resolveOwner(jdbc, req.userId());
        long id = AdminSql.insert(jdbc,
                "INSERT INTO study.flashcard_sets (user_id, name, description, visibility) VALUES (?, ?, ?, ?)",
                owner, req.name().trim(), AdminSql.blankToNull(req.description()),
                visibility(req.visibility()));
        List<Long> ids = new ArrayList<>();
        if (req.cards() != null) {
            int order = 0;
            for (CardInput card : req.cards()) {
                ids.add(insertCard(id, card, order++));
            }
        }
        auditor.log(admin, "FLASHCARD_SET_CREATED", target(id, req.name()),
                owner == AdminSql.OFFICIAL_USER_ID ? AdminSql.OFFICIAL_NAME : "Chủ sở hữu #" + owner);
        return new Created(id, ids);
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
    public Created addCards(long setId, List<CardInput> cards, String admin) {
        FlashcardSetRow set = row(setId);
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM study.flashcards WHERE set_id = ?", Integer.class, setId);
        if ((count == null ? 0 : count) + cards.size() > MAX_CARDS_PER_SET) {
            throw new IllegalArgumentException("Mỗi bộ tối đa " + MAX_CARDS_PER_SET + " thẻ");
        }
        Integer max = jdbc.queryForObject(
                "SELECT COALESCE(MAX(sort_order), -1) FROM study.flashcards WHERE set_id = ?",
                Integer.class, setId);
        int order = (max == null ? -1 : max) + 1;
        List<Long> ids = new ArrayList<>();
        for (CardInput card : cards) {
            ids.add(insertCard(setId, card, order++));
        }
        touch(setId);
        auditor.log(admin, "FLASHCARD_CARD_ADDED", target(setId, set.name()),
                cards.size() == 1 ? cards.get(0).term() : cards.size() + " thẻ");
        return new Created(setId, ids);
    }

    @Transactional
    public FlashcardSetDetail updateCard(long setId, long cardId, CardInput card, String admin) {
        FlashcardSetRow set = row(setId);
        int n = jdbc.update("UPDATE study.flashcards SET term = ?, definition = ?, "
                        + "updated_at = CURRENT_TIMESTAMP WHERE id = ? AND set_id = ?",
                card.term().trim(), card.definition().trim(), cardId, setId);
        if (n == 0) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thẻ");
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
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thẻ");
        }
        jdbc.update("DELETE FROM study.flashcard_progress WHERE card_id = ?", cardId);
        jdbc.update("DELETE FROM study.flashcard_images WHERE card_id = ?", cardId);
        jdbc.update("DELETE FROM study.flashcards WHERE id = ?", cardId);
        touch(setId);
        auditor.log(admin, "FLASHCARD_CARD_REMOVED", target(setId, set.name()), "Thẻ #" + cardId);
        return get(setId);
    }

    // ------------------------------------------------------------------ anh

    /** Anh da luu (JPEG vuong) de xem truoc trong webadmin. */
    @Transactional(readOnly = true)
    public byte[] image(long setId, long cardId, String side) {
        requireCard(setId, cardId);
        List<byte[]> rows = jdbc.query(
                "SELECT data FROM study.flashcard_images WHERE card_id = ? AND side = ?",
                (rs, i) -> rs.getBytes("data"), cardId, side(side));
        if (rows.isEmpty()) {
            throw new AppException(ErrorCode.NOT_FOUND, "Thẻ chưa có ảnh ở mặt này");
        }
        return rows.get(0);
    }

    /** Dat anh tu byte tai len. Anh duoc cat vuong chinh giua va nen. */
    public FlashcardSetDetail setImage(long setId, long cardId, String side, byte[] raw, String admin) {
        FlashcardSetRow set = row(setId);
        requireCard(setId, cardId);
        storeImage(cardId, side(side), AdminImageProcessor.squareJpeg(raw));
        touch(setId);
        auditor.log(admin, "FLASHCARD_CARD_UPDATED", target(setId, set.name()),
                "Ảnh " + sideLabel(side) + " thẻ #" + cardId);
        return get(setId);
    }

    /** Dat anh tu URL (tai ve o server, cat vuong, nen). */
    public FlashcardSetDetail setImageFromUrl(long setId, long cardId, String side, String url, String admin) {
        return setImage(setId, cardId, side, fetcher.fetch(url), admin);
    }

    @Transactional
    public FlashcardSetDetail removeImage(long setId, long cardId, String side, String admin) {
        FlashcardSetRow set = row(setId);
        requireCard(setId, cardId);
        int n = jdbc.update("DELETE FROM study.flashcard_images WHERE card_id = ? AND side = ?",
                cardId, side(side));
        if (n == 0) {
            throw new AppException(ErrorCode.NOT_FOUND, "Thẻ chưa có ảnh ở mặt này");
        }
        touch(setId);
        auditor.log(admin, "FLASHCARD_CARD_UPDATED", target(setId, set.name()),
                "Xóa ảnh " + sideLabel(side) + " thẻ #" + cardId);
        return get(setId);
    }

    /**
     * Tai anh cho cac the vua tao theo URL trong {@code inputs} (cung thu tu {@code cardIds}).
     * Chay song song, co tong thoi gian toi da; anh loi/het gio chi sinh canh bao, the van con.
     * Khong dung @Transactional: moi anh la mot lenh ghi rieng, mang khong giu giao dich.
     */
    public List<String> attachImages(List<Long> cardIds, List<CardInput> inputs) {
        List<Callable<String>> jobs = new ArrayList<>();
        for (int i = 0; i < inputs.size() && i < cardIds.size(); i++) {
            CardInput input = inputs.get(i);
            long cardId = cardIds.get(i);
            String label = "Thẻ " + (i + 1) + " \"" + shorten(input.term()) + "\"";
            if (AdminSql.blankToNull(input.frontImage()) != null) {
                jobs.add(imageJob(cardId, "FRONT", input.frontImage().trim(), label + " (mặt trước)"));
            }
            if (AdminSql.blankToNull(input.backImage()) != null) {
                jobs.add(imageJob(cardId, "BACK", input.backImage().trim(), label + " (mặt sau)"));
            }
        }
        if (jobs.isEmpty()) {
            return List.of();
        }
        ExecutorService pool = Executors.newFixedThreadPool(Math.min(IMAGE_THREADS, jobs.size()));
        List<String> warnings = new ArrayList<>();
        try {
            List<Future<String>> futures = pool.invokeAll(jobs, IMAGE_BUDGET_SECONDS, TimeUnit.SECONDS);
            int timedOut = 0;
            for (Future<String> f : futures) {
                if (f.isCancelled()) {
                    timedOut++;
                    continue;
                }
                try {
                    String warning = f.get();
                    if (warning != null) {
                        warnings.add(warning);
                    }
                } catch (Exception e) {
                    warnings.add("Lỗi không xác định khi tải ảnh");
                }
            }
            if (timedOut > 0) {
                warnings.add(timedOut + " ảnh chưa kịp tải (quá " + IMAGE_BUDGET_SECONDS
                        + " giây). Mở thẻ và thêm lại ảnh đó.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            warnings.add("Việc tải ảnh bị gián đoạn");
        } finally {
            pool.shutdownNow();
        }
        return warnings;
    }

    private Callable<String> imageJob(long cardId, String side, String url, String label) {
        return () -> {
            try {
                storeImage(cardId, side, AdminImageProcessor.squareJpeg(fetcher.fetch(url)));
                return null;
            } catch (IllegalArgumentException e) {
                return label + ": " + e.getMessage();
            }
        };
    }

    private void storeImage(long cardId, String side, byte[] jpeg) {
        jdbc.update("DELETE FROM study.flashcard_images WHERE card_id = ? AND side = ?", cardId, side);
        jdbc.update("INSERT INTO study.flashcard_images (card_id, side, content_type, data) VALUES (?, ?, ?, ?)",
                cardId, side, "image/jpeg", jpeg);
    }

    private void requireCard(long setId, long cardId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM study.flashcards WHERE id = ? AND set_id = ?",
                Integer.class, cardId, setId);
        if (n == null || n == 0) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thẻ");
        }
    }

    private static String side(String value) {
        String v = value == null ? "" : value.trim().toUpperCase();
        if (!v.equals("FRONT") && !v.equals("BACK")) {
            throw new IllegalArgumentException("Mặt thẻ chỉ là front hoặc back");
        }
        return v;
    }

    private static String sideLabel(String value) {
        return side(value).equals("FRONT") ? "mặt trước" : "mặt sau";
    }

    private static String shorten(String text) {
        String t = text == null ? "" : text.trim();
        return t.length() <= 30 ? t : t.substring(0, 29) + "…";
    }

    // ------------------------------------------------------------------

    private FlashcardSetRow row(long id) {
        List<FlashcardSetRow> rows = jdbc.query(
                SELECT + " FROM study.flashcard_sets s WHERE s.id = ?", ROW, id);
        if (rows.isEmpty()) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy bộ flashcard");
        }
        return rows.get(0);
    }

    private List<FlashcardCardView> cards(long setId) {
        return jdbc.query("SELECT c.id, c.term, c.definition, c.sort_order, "
                        + "EXISTS (SELECT 1 FROM study.flashcard_images i WHERE i.card_id = c.id AND i.side = 'FRONT') AS has_front, "
                        + "EXISTS (SELECT 1 FROM study.flashcard_images i WHERE i.card_id = c.id AND i.side = 'BACK') AS has_back "
                        + "FROM study.flashcards c WHERE c.set_id = ? ORDER BY c.sort_order, c.id",
                (rs, i) -> new FlashcardCardView(rs.getLong("id"), rs.getString("term"),
                        rs.getString("definition"), rs.getInt("sort_order"),
                        rs.getBoolean("has_front"), rs.getBoolean("has_back")), setId);
    }

    private long insertCard(long setId, CardInput card, int order) {
        return AdminSql.insert(jdbc,
                "INSERT INTO study.flashcards (set_id, term, definition, sort_order) VALUES (?, ?, ?, ?)",
                setId, card.term().trim(), card.definition().trim(), order);
    }

    private void touch(long setId) {
        jdbc.update("UPDATE study.flashcard_sets SET version = version + 1, "
                + "updated_at = CURRENT_TIMESTAMP WHERE id = ?", setId);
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
