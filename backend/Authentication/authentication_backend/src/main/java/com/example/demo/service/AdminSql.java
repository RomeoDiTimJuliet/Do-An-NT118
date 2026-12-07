package com.example.demo.service;

import com.example.demo.dto.admin.PageResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Ham SQL dung chung cho cac man quan tri noi dung (chay duoc tren PostgreSQL va H2). */
final class AdminSql {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private AdminSql() {
    }

    /** Dieu kien WHERE kem tham so. */
    record Filter(String sql, List<Object> args) {

        /** {@code base} la dieu kien co dinh; {@code q} tim khong phan biet hoa thuong tren cac cot. */
        static Filter of(String base, String q, String... columns) {
            List<Object> args = new ArrayList<>();
            StringBuilder sql = new StringBuilder(base);
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                sql.append(" AND (");
                for (int i = 0; i < columns.length; i++) {
                    if (i > 0) {
                        sql.append(" OR ");
                    }
                    sql.append("lower(").append(columns[i]).append(") LIKE ? ESCAPE '\\'");
                    args.add(like);
                }
                sql.append(")");
            }
            return new Filter(sql.toString(), args);
        }
    }

    static <T> PageResponse<T> page(
            JdbcTemplate jdbc, String select, String from, Filter filter, String orderBy,
            int page, int size, RowMapper<T> mapper) {
        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);

        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM " + from + " WHERE " + filter.sql(),
                Long.class, filter.args().toArray());
        long count = total == null ? 0 : total;

        List<Object> args = new ArrayList<>(filter.args());
        args.add(safeSize);
        args.add((long) safePage * safeSize);
        List<T> rows = jdbc.query(
                select + " FROM " + from + " WHERE " + filter.sql()
                        + " ORDER BY " + orderBy + " LIMIT ? OFFSET ?",
                mapper, args.toArray());

        int totalPages = (int) Math.max(1, (count + safeSize - 1) / safeSize);
        return new PageResponse<>(rows, safePage, safeSize, count, totalPages,
                safePage + 1 < totalPages, safePage > 0);
    }

    /** INSERT ... roi tra ve id (cot {@code id} tu sinh). */
    static long insert(JdbcTemplate jdbc, String sql, Object... args) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, keys);
        Number key = keys.getKey();
        if (key == null) {
            throw new IllegalStateException("Không lấy được id vừa tạo");
        }
        return key.longValue();
    }

    static Instant ts(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toInstant();
    }

    static String randomCode(int length) {
        java.security.SecureRandom random = new java.security.SecureRandom();
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
