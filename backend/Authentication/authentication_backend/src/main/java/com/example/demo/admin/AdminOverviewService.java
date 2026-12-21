package com.example.demo.admin;

import com.example.demo.admin.AdminContentDTO.OverviewStats;
import com.example.demo.admin.AdminContentDTO.OverviewStats.Daily;
import com.example.demo.admin.AdminContentDTO.OverviewStats.Ranked;
import com.example.demo.admin.AdminContentDTO.OverviewStats.Totals;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Số liệu tổng hợp cho màn Tổng quan. Mỗi truy vấn tự bảo vệ: nếu một schema chưa có
 * (môi trường chỉ chạy một phần các service) thì phần đó trả về rỗng thay vì làm hỏng cả trang.
 */
@Service
public class AdminOverviewService {

    private static final Logger log = LoggerFactory.getLogger(AdminOverviewService.class);
    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter LABEL = DateTimeFormatter.ofPattern("dd/MM");
    static final int DAYS = 14;
    /** Chặn bộ nhớ: tối đa số hàng thô đọc về để gộp theo ngày/khoảng điểm. */
    private static final int ROW_CAP = 200_000;
    private static final String[] BUCKETS = {"0-20%", "20-40%", "40-60%", "60-80%", "80-100%"};

    private final JdbcTemplate jdbc;

    public AdminOverviewService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public OverviewStats overview() {
        long studySeconds = safe(() -> n("SELECT COALESCE(SUM(total_active_seconds), 0) FROM study.study_sessions"), 0L);
        Totals totals = new Totals(
                safe(() -> n("SELECT COUNT(*) FROM study.flashcard_sets"), 0L),
                safe(() -> n("SELECT COUNT(*) FROM study.flashcards"), 0L),
                safe(() -> n("SELECT COUNT(*) FROM test.tests WHERE deleted_at IS NULL"), 0L),
                safe(() -> n("SELECT COUNT(*) FROM test.test_questions q JOIN test.tests t ON t.id = q.test_id "
                        + "WHERE t.deleted_at IS NULL"), 0L),
                safe(() -> n("SELECT COUNT(*) FROM test.test_attempts WHERE status = 'SUBMITTED'"), 0L),
                safe(() -> n("SELECT COUNT(*) FROM grp.study_groups WHERE deleted_at IS NULL"), 0L),
                safe(() -> n("SELECT COUNT(*) FROM grp.group_members m JOIN grp.study_groups g ON g.id = m.group_id "
                        + "WHERE g.deleted_at IS NULL"), 0L),
                safe(() -> n("SELECT COUNT(*) FROM study.study_sessions"), 0L),
                studySeconds / 3600);

        return new OverviewStats(
                totals,
                grouped("SELECT status, COUNT(*) FROM test.tests WHERE deleted_at IS NULL GROUP BY status", 1),
                grouped("SELECT visibility, COUNT(*) FROM study.flashcard_sets GROUP BY visibility", 1),
                grouped("SELECT status, COUNT(*) FROM study.flashcard_progress GROUP BY status", 1),
                scoreBuckets(),
                grouped("SELECT activity_type, COALESCE(SUM(total_active_seconds), 0) FROM study.study_sessions "
                        + "GROUP BY activity_type", 60),
                ranked("SELECT t.id, t.title, COUNT(a.id) FROM test.tests t JOIN test.test_attempts a "
                        + "ON a.test_id = t.id WHERE t.deleted_at IS NULL GROUP BY t.id, t.title "
                        + "ORDER BY 3 DESC, t.id LIMIT 5"),
                ranked("SELECT g.id, g.name, COUNT(m.id) FROM grp.study_groups g LEFT JOIN grp.group_members m "
                        + "ON m.group_id = g.id WHERE g.deleted_at IS NULL GROUP BY g.id, g.name "
                        + "ORDER BY 3 DESC, g.id LIMIT 5"),
                daily());
    }

    // ------------------------------------------------------------------

    private long n(String sql) {
        Long value = jdbc.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    private <T> T safe(Supplier<T> query, T fallback) {
        try {
            return query.get();
        } catch (DataAccessException e) {
            log.warn("Bo qua so lieu tong quan (thieu bang?): {}", e.getMostSpecificCause().getMessage());
            return fallback;
        }
    }

    /** Hai cột (khóa, số) -> map giữ thứ tự; {@code divisor} để đổi giây sang phút. */
    private Map<String, Long> grouped(String sql, long divisor) {
        return safe(() -> {
            Map<String, Long> out = new LinkedHashMap<>();
            jdbc.query(sql, rs -> {
                out.put(String.valueOf(rs.getString(1)), rs.getLong(2) / divisor);
            });
            return out;
        }, new LinkedHashMap<>());
    }

    private List<Ranked> ranked(String sql) {
        return safe(() -> jdbc.query(sql, (rs, i) -> new Ranked(rs.getLong(1), rs.getString(2), rs.getLong(3))),
                new ArrayList<>());
    }

    private Map<String, Long> scoreBuckets() {
        Map<String, Long> out = new LinkedHashMap<>();
        for (String b : BUCKETS) {
            out.put(b, 0L);
        }
        safe(() -> {
            jdbc.query("SELECT correct_count, total_questions FROM test.test_attempts "
                    + "WHERE status = 'SUBMITTED' AND total_questions > 0 AND correct_count IS NOT NULL "
                    + "ORDER BY id DESC LIMIT " + ROW_CAP, rs -> {
                double ratio = (double) rs.getInt(1) / rs.getInt(2);
                int idx = Math.min(BUCKETS.length - 1, (int) Math.floor(ratio * BUCKETS.length));
                out.merge(BUCKETS[Math.max(0, idx)], 1L, Long::sum);
            });
            return null;
        }, null);
        return out;
    }

    private Daily daily() {
        LocalDate today = LocalDate.now(VN);
        LocalDate first = today.minusDays(DAYS - 1L);
        Timestamp from = Timestamp.from(first.atStartOfDay(VN).toInstant());

        List<String> labels = new ArrayList<>();
        for (int i = 0; i < DAYS; i++) {
            labels.add(first.plusDays(i).format(LABEL));
        }
        long[] users = new long[DAYS];
        long[] attempts = new long[DAYS];
        long[] minutes = new long[DAYS];

        safe(() -> {
            jdbc.query("SELECT created_at FROM users WHERE created_at >= ? LIMIT " + ROW_CAP, rs -> {
                add(users, rs.getTimestamp(1), first, 1);
            }, from);
            return null;
        }, null);
        safe(() -> {
            jdbc.query("SELECT started_at FROM test.test_attempts WHERE started_at >= ? LIMIT " + ROW_CAP, rs -> {
                add(attempts, rs.getTimestamp(1), first, 1);
            }, from);
            return null;
        }, null);
        safe(() -> {
            jdbc.query("SELECT started_at, total_active_seconds FROM study.study_sessions "
                    + "WHERE started_at >= ? LIMIT " + ROW_CAP, rs -> {
                add(minutes, rs.getTimestamp(1), first, rs.getLong(2) / 60);
            }, from);
            return null;
        }, null);

        return new Daily(labels, toList(users), toList(attempts), toList(minutes));
    }

    private static void add(long[] series, Timestamp at, LocalDate first, long amount) {
        if (at == null) {
            return;
        }
        Instant instant = at.toInstant();
        long idx = java.time.temporal.ChronoUnit.DAYS.between(first, instant.atZone(VN).toLocalDate());
        if (idx >= 0 && idx < series.length) {
            series[(int) idx] += amount;
        }
    }

    private static List<Long> toList(long[] values) {
        List<Long> out = new ArrayList<>(values.length);
        for (long v : values) {
            out.add(v);
        }
        return out;
    }
}
