package com.doan.studyy.data.model;

/**
 * Duong nao da dong phien hoc, khop voi {@code StudyClosedReason} cua backend.
 *
 * <p>Ba gia tri nay thay cho viec truoc day cung mot hanh dong cho ra hai ket
 * qua khac nhau (COMPLETED o {@code /end} va CANCELLED o logout).
 */
public enum StudyClosedReason {

    /** Nguoi dung chu dong bam ket thuc. */
    MANUAL,

    /** Auth service dong khi nguoi dung dang xuat. */
    LOGOUT,

    /** Job quet phat hien app da chet (qua han heartbeat). */
    STALE
}
