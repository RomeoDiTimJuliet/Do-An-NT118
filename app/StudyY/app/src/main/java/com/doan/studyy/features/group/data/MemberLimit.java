package com.doan.studyy.features.group.data;

import androidx.annotation.Nullable;

/** Giới hạn số thành viên của nhóm: 2..50 (khớp backend). */
public final class MemberLimit {

    public static final int MIN = 2;
    public static final int MAX = 50;
    public static final int DEFAULT = 50;
    public static final int STEP = 5;

    private MemberLimit() {
    }

    public static boolean isValid(int value) {
        return value >= MIN && value <= MAX;
    }

    /** Rỗng -> mặc định; không phải số -> -1. */
    public static int parse(@Nullable String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            return DEFAULT;
        }
        if (t.length() > 9 || !t.matches("\\d+")) {
            return -1;
        }
        return Integer.parseInt(t);
    }

    /** Tăng/giảm {@code delta} rồi giữ trong khoảng hợp lệ. */
    public static int step(int current, int delta) {
        return Math.max(MIN, Math.min(MAX, current + delta));
    }
}
