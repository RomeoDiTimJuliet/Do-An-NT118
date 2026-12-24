package com.doan.studyy.features.mission.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.StudyActivityType;

/**
 * Luật nhập form Mục tiêu (thuần Java, test được): ô thời gian chỉ nhận số và
 * đơn vị mặc định là phút; giới hạn khớp backend (<= 24 giờ, số lượng <= 10000).
 */
public final class GoalForm {

    public static final int MAX_MINUTES = 24 * 60;
    public static final int MAX_COUNT = 10_000;

    private GoalForm() {
    }

    /** Chỉ Flashcard và Luyện đề có "số lượng" (thẻ / đề). */
    public static boolean usesCount(@NonNull StudyActivityType type) {
        return type == StudyActivityType.FLASHCARD || type == StudyActivityType.TEST;
    }

    @NonNull
    public static Result validate(
            @NonNull StudyActivityType type,
            @Nullable String minutesText,
            @Nullable String countText
    ) {
        if (type == StudyActivityType.GROUP_STUDY) {
            return Result.error("Không đặt mục tiêu cho học nhóm");
        }
        long minutes = parse(minutesText);
        if (minutes == INVALID || minutes > MAX_MINUTES) {
            return Result.error("Thời gian từ 1 đến " + MAX_MINUTES + " phút");
        }
        long count = 0;
        if (usesCount(type)) {
            count = parse(countText);
            if (count == INVALID || count > MAX_COUNT) {
                return Result.error("Số lượng từ 1 đến " + MAX_COUNT);
            }
        }
        if (minutes == 0 && count == 0) {
            return Result.error(usesCount(type)
                    ? "Nhập số phút hoặc số lượng"
                    : "Nhập số phút lớn hơn 0");
        }
        return Result.ok(minutes * 60L, (int) count);
    }

    private static final long INVALID = -1L;

    /** Rỗng = 0; chỉ chữ số (tối đa 9 chữ số); còn lại = {@link #INVALID}. */
    private static long parse(@Nullable String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            return 0L;
        }
        if (t.length() > 9 || !t.matches("\\d+")) {
            return INVALID;
        }
        return Long.parseLong(t);
    }

    public static final class Result {
        private final long targetSeconds;
        private final int targetCount;
        @Nullable
        private final String error;

        private Result(long targetSeconds, int targetCount, @Nullable String error) {
            this.targetSeconds = targetSeconds;
            this.targetCount = targetCount;
            this.error = error;
        }

        static Result ok(long seconds, int count) {
            return new Result(seconds, count, null);
        }

        static Result error(@NonNull String message) {
            return new Result(0L, 0, message);
        }

        public boolean isOk() {
            return error == null;
        }

        @Nullable
        public String getError() {
            return error;
        }

        public long getTargetSeconds() {
            return targetSeconds;
        }

        public int getTargetCount() {
            return targetCount;
        }
    }
}
