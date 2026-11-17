package com.doan.studyy.features.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.test.data.TestSampleData;
import com.doan.studyy.features.test.data.TestSampleData.Exam;
import com.doan.studyy.features.test.data.TestSession;

import org.junit.Test;

public class TestSessionTest {

    private TestSession newSession() {
        Exam exam = TestSampleData.byId(0);
        return TestSession.start(exam, TestSampleData.questionsFor(exam), 0L);
    }

    @Test
    public void unansweredCountsAsWrong() {
        TestSession s = newSession();
        assertEquals(0, s.correctCount());
        assertEquals(s.size(), s.wrongIndexes().size());
        assertEquals(0, s.percent());
    }

    @Test
    public void scoringCountsOnlyCorrectAnswers() {
        TestSession s = newSession();
        s.select(0, s.question(0).correct);
        s.select(1, (s.question(1).correct + 1) % 4);
        assertEquals(1, s.correctCount());
        assertEquals(2, s.answeredCount());
        assertFalse(s.wrongIndexes().contains(0));
        assertTrue(s.wrongIndexes().contains(1));
        assertEquals(Math.round(100f / s.size()), s.percent());
    }

    @Test
    public void indexIsClamped() {
        TestSession s = newSession();
        s.setIndex(-5);
        assertEquals(0, s.index());
        s.setIndex(999);
        assertEquals(s.size() - 1, s.index());
    }

    @Test
    public void flagToggles() {
        TestSession s = newSession();
        s.toggleFlag(2);
        assertEquals(1, s.flaggedCount());
        assertTrue(s.flaggedIndexes().contains(2));
        s.toggleFlag(2);
        assertEquals(0, s.flaggedCount());
    }

    @Test
    public void durationAndRemainingUseGivenClock() {
        TestSession s = newSession();
        s.finish(90_000L);
        assertEquals(90L, s.durationSeconds());
        s.finish(500_000L);
        assertEquals(90L, s.durationSeconds());
        assertEquals(s.exam().minutes * 60L - 30, s.remainingSeconds(30_000L));
        assertEquals(0L, s.remainingSeconds(Long.MAX_VALUE / 2));
    }

    @Test
    public void retrySessionIsMarked() {
        TestSession first = newSession();
        assertFalse(first.isRetry());
        TestSession retry = TestSession.startRetry(first.exam(),
                TestSampleData.questionsFor(first.exam()).subList(0, 2));
        assertTrue(retry.isRetry());
        assertEquals(2, retry.size());
    }

    @Test
    public void recordScoreMovesExamToCompleted() {
        Exam exam = TestSampleData.byId(1);
        int before = TestSampleData.completed().size();
        boolean wasDone = exam.score >= 0;
        TestSampleData.recordScore(1, 80);
        assertTrue(TestSampleData.completed().contains(exam));
        assertEquals(wasDone ? before : before + 1, TestSampleData.completed().size());
        exam.score = -1;
    }
}
