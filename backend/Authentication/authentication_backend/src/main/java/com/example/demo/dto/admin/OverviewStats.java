package com.example.demo.dto.admin;

import java.util.List;
import java.util.Map;

/** Số liệu cho các biểu đồ ở màn Tổng quan của webadmin. */
public record OverviewStats(
        Totals totals,
        /** Đề theo trạng thái (DRAFT, PUBLISHED...). */
        Map<String, Long> testsByStatus,
        /** Bộ flashcard theo hiển thị (PUBLIC, PRIVATE). */
        Map<String, Long> setsByVisibility,
        /** Tiến độ học thẻ (MASTERED, REVIEW). */
        Map<String, Long> cardProgress,
        /** Lượt làm bài theo khoảng điểm: "0-20%", ... */
        Map<String, Long> scoreBuckets,
        /** Số phút học theo loại hoạt động (FLASHCARD, TEST, GROUP_STUDY, OUTSIDE_STUDY). */
        Map<String, Long> studyMinutesByActivity,
        List<Ranked> topTests,
        List<Ranked> topGroups,
        Daily daily) {

    public record Totals(
            long flashcardSets, long flashcards, long tests, long questions,
            long attempts, long groups, long groupMembers, long studySessions, long studyHours) {
    }

    /** Một dòng xếp hạng (đề nhiều lượt làm nhất, nhóm đông nhất). */
    public record Ranked(long id, String name, long value) {
    }

    /** Chuỗi theo ngày (giờ Việt Nam), cùng độ dài với {@code labels}. */
    public record Daily(
            List<String> labels, List<Long> newUsers, List<Long> testAttempts, List<Long> studyMinutes) {
    }
}
