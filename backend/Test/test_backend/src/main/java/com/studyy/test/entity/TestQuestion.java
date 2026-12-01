package com.studyy.test.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "test_questions",
        schema = "test",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_test_question_order",
                        columnNames = {
                                "test_id",
                                "question_order"
                        }
                )
        }
)
public class TestQuestion {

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
            name = "question_order",
            nullable = false
    )
    private Integer questionOrder;

    @Column(
            name = "content",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String content;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private Instant updatedAt;

    public TestQuestion() {
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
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

    public Integer getQuestionOrder() {
        return questionOrder;
    }

    public void setQuestionOrder(Integer questionOrder) {
        this.questionOrder = questionOrder;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}