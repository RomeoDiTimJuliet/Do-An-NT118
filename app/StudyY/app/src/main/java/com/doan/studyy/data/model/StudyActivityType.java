package com.doan.studyy.data.model;

/**
 * Loai phien hoc, khop voi {@code StudyActivityType} cua study service.
 *
 * <p>Ten enum PHAI giong het backend vi duoc gui thang trong
 * {@code {"activityType":"OUTSIDE_STUDY"}}.
 */
public enum StudyActivityType {

    /** Hoc ngoai app: phien bat dau o {@code WAITING}, chi tinh gio khi up may. */
    OUTSIDE_STUDY,

    /** Hoc bang flashcard trong app: tinh gio ngay khi bat dau. */
    FLASHCARD,

    /** Lam bai test trong app: tinh gio ngay khi bat dau. */
    TEST,

    /** Hoc nhom: tinh gio ngay khi bat dau. */
    GROUP_STUDY
}
