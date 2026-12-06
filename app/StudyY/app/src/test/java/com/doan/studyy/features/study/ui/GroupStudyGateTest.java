package com.doan.studyy.features.study.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.data.model.StudyActivityType;

import org.junit.Test;

/** Quy tắc tính giờ học nhóm: không bao giờ có hai phiên cùng tính giờ (không cộng đôi). */
public class GroupStudyGateTest {

    @Test
    public void groupRunsOnlyWhileInCallAndNothingElseHolds() {
        GroupStudyGate gate = new GroupStudyGate();
        assertFalse(gate.shouldRun());

        gate.setInCall(true);
        assertTrue(gate.shouldRun());

        gate.hold(); // mở Flashcard
        assertFalse(gate.shouldRun());

        gate.release(); // đóng Flashcard, vẫn còn trong cuộc gọi
        assertTrue(gate.shouldRun());

        gate.setInCall(false);
        assertFalse(gate.shouldRun());
    }

    @Test
    public void twoHoldersNeedBothReleased() {
        GroupStudyGate gate = new GroupStudyGate();
        gate.setInCall(true);
        gate.hold(); // Flashcard
        gate.hold(); // Luyện đề
        gate.release();
        assertFalse(gate.shouldRun());
        gate.release();
        assertTrue(gate.shouldRun());
    }

    @Test
    public void extraReleaseDoesNotGoNegative() {
        GroupStudyGate gate = new GroupStudyGate();
        gate.setInCall(true);
        gate.release();
        gate.release();
        gate.hold();
        assertFalse("hold sau release thừa vẫn phải chặn", gate.shouldRun());
    }

    @Test
    public void flashcardAndTestClosePausedOrGroupSessions() {
        // Phiên nhóm đang tính giờ: nhường cho Flashcard / Luyện đề.
        assertTrue(GroupStudyGate.mustCloseOther(StudyActivityType.FLASHCARD,
                StudyActivityType.GROUP_STUDY, false, true));
        assertTrue(GroupStudyGate.mustCloseOther(StudyActivityType.TEST,
                StudyActivityType.GROUP_STUDY, false, true));
        // Phiên chờ / tạm dừng của loại khác chặn mãi: đóng.
        assertTrue(GroupStudyGate.mustCloseOther(StudyActivityType.FLASHCARD,
                StudyActivityType.OUTSIDE_STUDY, false, false));
    }

    @Test
    public void neverDoubleCountsAnotherCountingSession() {
        // Học ngoài app đang tính giờ: Flashcard không đóng nó (và sẽ không tính).
        assertFalse(GroupStudyGate.mustCloseOther(StudyActivityType.FLASHCARD,
                StudyActivityType.OUTSIDE_STUDY, false, true));
        assertFalse(GroupStudyGate.mustCloseOther(StudyActivityType.TEST,
                StudyActivityType.FLASHCARD, false, true));
    }

    @Test
    public void groupNeverClosesAnyoneElsesSession() {
        assertFalse(GroupStudyGate.mustCloseOther(StudyActivityType.GROUP_STUDY,
                StudyActivityType.OUTSIDE_STUDY, false, false));
        assertFalse(GroupStudyGate.mustCloseOther(StudyActivityType.GROUP_STUDY,
                StudyActivityType.FLASHCARD, false, true));
    }

    @Test
    public void sameTypeOrFinishedSessionIsLeftAlone() {
        assertFalse(GroupStudyGate.mustCloseOther(StudyActivityType.FLASHCARD,
                StudyActivityType.FLASHCARD, false, true));
        assertFalse(GroupStudyGate.mustCloseOther(StudyActivityType.FLASHCARD,
                StudyActivityType.GROUP_STUDY, true, false));
    }
}
