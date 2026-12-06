package com.doan.studyy.features.study.ui;

import com.doan.studyy.data.model.StudyActivityType;

/**
 * Quy tắc tính giờ học nhóm, thuần (không Android) nên test được bằng JUnit.
 *
 * <p>Server chỉ cho một phiên đang mở trên mỗi người dùng, nên thời gian không thể cộng đôi nếu
 * app cũng chỉ giữ một phiên: phòng họp giữ phiên GROUP_STUDY, và khi Flashcard / Luyện đề mở
 * thì nhường (đóng phiên nhóm để tính đúng loại FLASHCARD / TEST), đóng xong thì nhóm tính tiếp
 * nếu vẫn còn trong cuộc gọi.
 */
final class GroupStudyGate {

    private boolean inCall;
    private int holds;

    /** Đang trong cuộc gọi (đã kết nối) hay không. */
    void setInCall(boolean value) {
        inCall = value;
    }

    /** Một màn Flashcard / Luyện đề bắt đầu tính giờ riêng. */
    void hold() {
        holds++;
    }

    /** Màn đó dừng tính giờ. Gọi thừa không làm số đếm âm. */
    void release() {
        if (holds > 0) {
            holds--;
        }
    }

    /** True khi nên có phiên GROUP_STUDY đang chạy. */
    boolean shouldRun() {
        return inCall && holds == 0;
    }

    /**
     * True khi phiên {@code other} đang mở trên server phải bị đóng để {@code own} bắt đầu.
     *
     * <p>Học nhóm không bao giờ đóng phiên của loại khác (vào phòng họp không được làm mất phiên
     * học ngoài app đang chờ). Flashcard / Luyện đề thì đóng phiên không tính giờ (WAITING /
     * PAUSED) của loại khác vì server không tự đóng nó và nó chặn mãi, và đóng cả phiên nhóm đang
     * tính giờ để tính đúng loại. Phiên khác đang tính giờ thì giữ nguyên, {@code own} không
     * tính để khỏi cộng đôi.
     */
    static boolean mustCloseOther(
            StudyActivityType own,
            StudyActivityType other,
            boolean otherFinished,
            boolean otherCounting
    ) {
        if (own == StudyActivityType.GROUP_STUDY || other == own || otherFinished) {
            return false;
        }
        if (!otherCounting) {
            return true;
        }
        return other == StudyActivityType.GROUP_STUDY;
    }
}
