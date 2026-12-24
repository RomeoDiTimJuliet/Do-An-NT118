package com.doan.studyy.data.model;

/**
 * Loại phiên học, khớp với {@code StudyActivityType} của study service.
 *
 * <p>Tên enum PHẢI giống hết backend vì được gửi thẳng trong
 * {@code {"activityType":"OUTSIDE_STUDY"}}.
 */
public enum StudyActivityType {

    /** Học ngoài app: phiên bắt đầu ở {@code WAITING}, chỉ tính giờ khi úp máy. */
    OUTSIDE_STUDY,

    /** Học bằng flashcard trong app: tính giờ ngay khi bắt đầu. */
    FLASHCARD,

    /** Làm bài test trong app: tính giờ ngay khi bắt đầu. */
    TEST,

    /** Học nhóm: tính giờ ngay khi bắt đầu. */
    GROUP_STUDY
}
