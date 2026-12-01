package com.studyy.test.entity;

import jakarta.persistence.*;

@Entity
@Table(
        name = "test_question_options",
        schema = "test",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_test_option_order",
                        columnNames = {
                                "question_id",
                                "option_order"
                        }
                ),
                @UniqueConstraint(
                        name = "uq_test_option_id_question",
                        columnNames = {
                                "id",
                                "question_id"
                        }
                )
        }
)
public class TestQuestionOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "question_id",
            nullable = false
    )
    private TestQuestion question;

    @Column(
            name = "option_order",
            nullable = false
    )
    private Integer optionOrder;

    @Column(
            name = "content",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String content;

    @Column(
            name = "is_correct",
            nullable = false
    )
    private Boolean correct = false;

    public TestQuestionOption() {
    }

    public Long getId() {
        return id;
    }

    public TestQuestion getQuestion() {
        return question;
    }

    public void setQuestion(TestQuestion question) {
        this.question = question;
    }

    public Integer getOptionOrder() {
        return optionOrder;
    }

    public void setOptionOrder(Integer optionOrder) {
        this.optionOrder = optionOrder;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Boolean getCorrect() {
        return correct;
    }

    public void setCorrect(Boolean correct) {
        this.correct = correct;
    }
}