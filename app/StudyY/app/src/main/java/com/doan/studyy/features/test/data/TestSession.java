package com.doan.studyy.features.test.data;

import androidx.annotation.NonNull;

import com.doan.studyy.features.test.data.TestSampleData.Exam;
import com.doan.studyy.features.test.data.TestSampleData.Question;

import java.util.ArrayList;
import java.util.List;

/**
 * Một lượt làm bài đang diễn ra (chỉ giữ trong bộ nhớ). Các màn làm bài,
 * sơ đồ câu hỏi, kết quả và xem lại cùng đọc một đối tượng này.
 */
public final class TestSession {

    private static TestSession current;

    private final Exam exam;
    private final List<Question> questions;
    private final int[] answers;
    private final boolean[] flagged;
    private final long startedAt;
    private long finishedAt;
    private int index;
    private boolean retry;

    private TestSession(Exam exam, List<Question> questions, long now) {
        this.exam = exam;
        this.questions = questions;
        this.answers = new int[questions.size()];
        this.flagged = new boolean[questions.size()];
        java.util.Arrays.fill(answers, -1);
        this.startedAt = now;
    }

    @NonNull
    public static TestSession start(@NonNull Exam exam, @NonNull List<Question> questions, long now) {
        current = new TestSession(exam, new ArrayList<>(questions), now);
        return current;
    }

    @NonNull
    public static TestSession start(@NonNull Exam exam) {
        return start(exam, TestSampleData.questionsFor(exam), System.currentTimeMillis());
    }

    /** Lượt làm lại các câu sai: không ghi đè điểm của đề. */
    @NonNull
    public static TestSession startRetry(@NonNull Exam exam, @NonNull List<Question> questions) {
        TestSession s = start(exam, questions, System.currentTimeMillis());
        s.retry = true;
        return s;
    }

    public boolean isRetry() {
        return retry;
    }

    public boolean isFinished() {
        return finishedAt != 0;
    }

    /** Lượt đang làm; nếu chưa có thì mở đề đầu tiên để màn nào cũng có dữ liệu. */
    @NonNull
    public static TestSession current() {
        if (current == null) {
            start(TestSampleData.byId(0));
        }
        return current;
    }

    @NonNull
    public Exam exam() {
        return exam;
    }

    public int size() {
        return questions.size();
    }

    @NonNull
    public Question question(int i) {
        return questions.get(i);
    }

    public int index() {
        return index;
    }

    public void setIndex(int i) {
        index = Math.max(0, Math.min(i, size() - 1));
    }

    public int answer(int i) {
        return answers[i];
    }

    public void select(int i, int option) {
        answers[i] = option;
    }

    public boolean isFlagged(int i) {
        return flagged[i];
    }

    public void toggleFlag(int i) {
        flagged[i] = !flagged[i];
    }

    public int answeredCount() {
        int n = 0;
        for (int a : answers) {
            if (a >= 0) {
                n++;
            }
        }
        return n;
    }

    public int flaggedCount() {
        return flaggedIndexes().size();
    }

    @NonNull
    public List<Integer> flaggedIndexes() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < flagged.length; i++) {
            if (flagged[i]) {
                out.add(i);
            }
        }
        return out;
    }

    public int correctCount() {
        int n = 0;
        for (int i = 0; i < answers.length; i++) {
            if (answers[i] == questions.get(i).correct) {
                n++;
            }
        }
        return n;
    }

    /** Câu sai gồm cả câu bỏ trống. */
    @NonNull
    public List<Integer> wrongIndexes() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < answers.length; i++) {
            if (answers[i] != questions.get(i).correct) {
                out.add(i);
            }
        }
        return out;
    }

    public int percent() {
        return size() == 0 ? 0 : Math.round(correctCount() * 100f / size());
    }

    public void finish(long now) {
        if (finishedAt == 0) {
            finishedAt = now;
        }
    }

    public long durationSeconds() {
        long end = finishedAt == 0 ? System.currentTimeMillis() : finishedAt;
        return Math.max(0, (end - startedAt) / 1000);
    }

    public long remainingSeconds(long now) {
        long left = exam.minutes * 60L - (now - startedAt) / 1000;
        return Math.max(0, left);
    }
}
