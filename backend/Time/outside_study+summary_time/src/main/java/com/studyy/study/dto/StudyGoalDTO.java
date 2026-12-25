package com.studyy.study.dto;

import com.studyy.study.enums.GoalScope;
import com.studyy.study.enums.StudyActivityType;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public final class StudyGoalDTO {

    private StudyGoalDTO() {}

    public record StudyGoalRequest(

            @NotNull(message = "Phạm vi mục tiêu không được để trống")
            GoalScope scope,

            /** Bắt buộc khi {@code DAILY}. */
            LocalDate goalDate,

            /** 1 = thứ 2 ... 7 = chủ nhật; bắt buộc khi {@code WEEKLY}. */
            Integer weekday,

            @NotNull(message = "Loại mục tiêu không được để trống")
            StudyActivityType goalType,

            @PositiveOrZero(message = "Thời gian mục tiêu không được âm")
            @Max(value = 86_400, message = "Thời gian mục tiêu tối đa 24 giờ")
            Long targetSeconds,

            @PositiveOrZero(message = "Số lượng mục tiêu không được âm")
            @Max(value = 10_000, message = "Số lượng mục tiêu quá lớn")
            Integer targetCount,

            Boolean repeatInDay
    ) {
    }

    /** Chỉ cho sửa các chỉ số; trường nào null thì giữ nguyên. */
    public record UpdateStudyGoalRequest(

            @PositiveOrZero(message = "Thời gian mục tiêu không được âm")
            @Max(value = 86_400, message = "Thời gian mục tiêu tối đa 24 giờ")
            Long targetSeconds,

            @PositiveOrZero(message = "Số lượng mục tiêu không được âm")
            @Max(value = 10_000, message = "Số lượng mục tiêu quá lớn")
            Integer targetCount,

            Boolean repeatInDay
    ) {
    }

    /**
     * Một mục tiêu kèm tiến độ.
     *
     * <p>{@code progressSeconds} là tổng giây của các phiên COMPLETED cùng loại,
     * bắt đầu trong ngày đang xét (theo múi giờ client gửi lên). Mục tiêu WEEKLY
     * tính tiến độ cho ngày được hỏi, hoặc lần xuất hiện gần nhất khi vừa tạo/sửa.
     */
    public record StudyGoalResponse(
            Long id,
            GoalScope scope,
            LocalDate goalDate,
            Integer weekday,
            StudyActivityType goalType,
            long targetSeconds,
            int targetCount,
            boolean repeatInDay,
            long progressSeconds
    ) {
    }

    /** Tóm tắt một ngày trong tuần để tô màu ô thứ (xám = chưa có mục tiêu). */
    public record StudyGoalWeekDay(
            LocalDate date,
            boolean hasGoal,
            long targetSeconds
    ) {
    }
}
