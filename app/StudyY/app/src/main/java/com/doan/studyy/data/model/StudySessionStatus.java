package com.doan.studyy.data.model;

/**
 * Trạng thái một phiên học, khớp với {@code StudySessionStatus} của backend.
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

    /** Đã tạo phiên nhưng chưa úp máy — chưa tính giây nào. */
    WAITING,

    /** Đang ghi nhận thời gian. */
    STUDYING,

    /** Tạm dừng, đã cộng dồn thời gian của segment vừa đóng. */
    PAUSED,

    /** Đã kết thúc và chốt số giây. */
    COMPLETED,

    /** Trạng thái cũ, không còn đường nào tạo ra. Giữ để đọc dữ liệu cũ. */
    CANCELLED;

    /** Phiên còn hiệu lực (chưa kết thúc) hay không. */
    public boolean isOpen() {
        return this != COMPLETED && this != CANCELLED;
    }

    /** Đang thực sự tính giờ hay không. */
    public boolean isCounting() {
        return this == STUDYING;
    }
}
