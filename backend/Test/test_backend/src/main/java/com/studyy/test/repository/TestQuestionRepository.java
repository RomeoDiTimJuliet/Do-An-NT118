package com.studyy.test.repository;

import com.studyy.test.entity.TestQuestion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TestQuestionRepository
        extends JpaRepository<TestQuestion, Long> {

    List<TestQuestion> findByTest_IdOrderByQuestionOrderAsc(
            Long testId
    );

    Optional<TestQuestion> findByIdAndTest_Id(
            Long questionId,
            Long testId
    );

    long countByTest_Id(
            Long testId
    );

    Optional<TestQuestion> findTopByTest_IdOrderByQuestionOrderDesc(
            Long testId
    );
}