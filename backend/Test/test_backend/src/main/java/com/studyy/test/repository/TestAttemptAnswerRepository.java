package com.studyy.test.repository;

import com.studyy.test.entity.TestAttemptAnswer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TestAttemptAnswerRepository
        extends JpaRepository<TestAttemptAnswer, Long> {

    List<TestAttemptAnswer>
    findByAttempt_IdOrderByQuestion_QuestionOrderAsc(
            Long attemptId
    );

    Optional<TestAttemptAnswer>
    findByAttempt_IdAndQuestion_Id(
            Long attemptId,
            Long questionId
    );

    List<TestAttemptAnswer>
    findByAttempt_IdAndCorrect(
            Long attemptId,
            Boolean correct
    );

    long countByAttempt_IdAndCorrectTrue(
            Long attemptId
    );
}
