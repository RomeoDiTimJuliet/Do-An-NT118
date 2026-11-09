package com.doan.studyy.data.model;

/**
 * Trang thai mot phien hoc, khop voi {@code StudySessionStatus} cua backend.
 *
 * <pre>
 * WAITING  ──face-down──▶  STUDYING  ──pick-up──▶  PAUSED
 *    │                        │                      │
 *    │                        └──── face-down ◀──────┘
 *    │                        │
 *    └────────────── end ─────┴──────▶ COMPLETED
 * </pre>
 */
public enum StudySessionStatus {

    /** Da tao phien nhung chua up may — chua tinh giay nao. */
    WAITING,

    /** Dang ghi nhan thoi gian. */
    STUDYING,

    /** Tam dung, da cong don thoi gian cua segment vua dong. */
    PAUSED,

    /** Da ket thuc va chot so giay. */
    COMPLETED,

    /** Trang thai cu, khong con duong nao tao ra. Giu de doc du lieu cu. */
    CANCELLED;

    /** Phien con hieu luc (chua ket thuc) hay khong. */
    public boolean isOpen() {
        return this != COMPLETED && this != CANCELLED;
    }

    /** Dang thuc su tinh gio hay khong. */
    public boolean isCounting() {
        return this == STUDYING;
    }
}
