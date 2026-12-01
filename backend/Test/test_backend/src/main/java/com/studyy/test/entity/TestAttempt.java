package com.studyy.test.entity;

import com.studyy.test.enums.TestAttemptClosedReason;
import com.studyy.test.enums.TestAttemptStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "test_attempts",
        schema = "test",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_test_attempt_number",
                        columnNames = {
                                "test_id",
                                "user_id",
                                "attempt_no"
                        }
                )
        }
)
public class TestAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "test_id",
            nullable = false
    )
    private StudyTest test;

    @Column(
            name = "user_id",
            nullable = false
    )
    private Long userId;

    @Column(
            name = "attempt_no",
            nullable = false
    )
    private Integer attemptNo;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private TestAttemptStatus status =
            TestAttemptStatus.IN_PROGRESS;

    @Column(
            name = "started_at",
            nullable = false,
            updatable = false
    )
    private Instant startedAt;

    @Column(
            name = "expires_at",
            nullable = false,
            updatable = false
    )
    private Instant expiresAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "closed_reason",
            length = 30
    )
    private TestAttemptClosedReason closedReason;

    @Column(
            name = "total_questions",
            nullable = false,
            updatable = false
    )
    private Integer totalQuestions;

    @Column(name = "correct_count")
    private Integer correctCount;

    public TestAttempt() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.startedAt == null) {
            this.startedAt = Instant.now();
        }

        if (this.status == null) {
            this.status = TestAttemptStatus.IN_PROGRESS;
        }
    }

    public Long getId() {
        return id;
    }

    public StudyTest getTest() {
        return test;
    }

    public void setTest(StudyTest test) {
        this.test = test;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getAttemptNo() {
        return attemptNo;
    }

    public void setAttemptNo(Integer attemptNo) {
        this.attemptNo = attemptNo;
    }

    public TestAttemptStatus getStatus() {
        return status;
    }

    public void setStatus(TestAttemptStatus status) {
        this.status = status;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public TestAttemptClosedReason getClosedReason() {
        return closedReason;
    }

    public void setClosedReason(
            TestAttemptClosedReason closedReason
    ) {
        this.closedReason = closedReason;
    }

    public Integer getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(Integer totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public Integer getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(Integer correctCount) {
        this.correctCount = correctCount;
    }
}