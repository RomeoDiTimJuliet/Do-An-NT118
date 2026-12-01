package com.studyy.test.repository;

import com.studyy.test.entity.TestQuestionOption;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TestQuestionOptionRepository
        extends JpaRepository<TestQuestionOption, Long> {

    List<TestQuestionOption>
    findByQuestion_IdOrderByOptionOrderAsc(
            Long questionId
    );

    Optional<TestQuestionOption>
    findByIdAndQuestion_Id(
            Long optionId,
            Long questionId
    );

    Optional<TestQuestionOption>
    findByQuestion_IdAndCorrectTrue(
            Long questionId
    );

    long countByQuestion_Id(
            Long questionId
    );

    long countByQuestion_IdAndCorrectTrue(
            Long questionId
    );

    Optional<TestQuestionOption>
    findTopByQuestion_IdOrderByOptionOrderDesc(
            Long questionId
    );
}