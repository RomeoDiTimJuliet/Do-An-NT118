package com.doan.studyy.data.model;

/**
 * Đường nào đã đóng phiên học, khớp với {@code StudyClosedReason} của backend.
 *
 * <p>Ba giá trị này thay cho việc trước đây cùng một hành động cho ra hai kết
 * quả khác nhau (COMPLETED ở {@code /end} và CANCELLED ở logout).
 */
public enum StudyClosedReason {

    /** Người dùng chủ động bấm kết thúc. */
    MANUAL,

    /** Auth service đóng khi người dùng đăng xuất. */
    LOGOUT,

    /** Job quét phát hiện app đã chết (quá hạn heartbeat). */
    STALE
}
