package com.studyy.test.service.attempt;

import com.studyy.test.dto.AttemptReviewDTO.AttemptReviewOptionResponse;
import com.studyy.test.dto.AttemptReviewDTO.AttemptReviewQuestionResponse;
import com.studyy.test.dto.AttemptReviewDTO.AttemptReviewResponse;
import com.studyy.test.entity.TestAttempt;
import com.studyy.test.entity.TestAttemptAnswer;
import com.studyy.test.entity.TestQuestion;
import com.studyy.test.entity.TestQuestionOption;
import com.studyy.test.enums.TestAttemptStatus;
import com.studyy.test.exception.attempt.AttemptNotFoundException;
import com.studyy.test.exception.attempt.AttemptNotSubmittedException;
import com.studyy.test.repository.TestAttemptAnswerRepository;
import com.studyy.test.repository.TestAttemptRepository;
import com.studyy.test.repository.TestQuestionOptionRepository;
import com.studyy.test.repository.TestQuestionRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AttemptReviewService {

    private final TestAttemptRepository attemptRepository;

    private final TestAttemptAnswerRepository answerRepository;

    private final TestQuestionRepository questionRepository;

    private final TestQuestionOptionRepository optionRepository;

    public AttemptReviewService(
            TestAttemptRepository attemptRepository,
            TestAttemptAnswerRepository answerRepository,
            TestQuestionRepository questionRepository,
            TestQuestionOptionRepository optionRepository
    ) {
        this.attemptRepository =
                attemptRepository;

        this.answerRepository =
                answerRepository;

        this.questionRepository =
                questionRepository;

        this.optionRepository =
                optionRepository;
    }

    /*
     * =========================================================
     * REVIEW ALL QUESTIONS
     * =========================================================
     */

    @Transactional(readOnly = true)
    public AttemptReviewResponse reviewAll(
            Long attemptId,
            Long userId
    ) {

        return buildReview(
                attemptId,
                userId,
                null
        );
    }

    /*
     * =========================================================
     * REVIEW CORRECT QUESTIONS ONLY
     * =========================================================
     */

    @Transactional(readOnly = true)
    public AttemptReviewResponse reviewCorrect(
            Long attemptId,
            Long userId
    ) {

        return buildReview(
                attemptId,
                userId,
                true
        );
    }

    /*
     * =========================================================
     * REVIEW WRONG QUESTIONS ONLY
     * =========================================================
     *
     * Câu bỏ trống cũng được tính là sai.
     */

    @Transactional(readOnly = true)
    public AttemptReviewResponse reviewWrong(
            Long attemptId,
            Long userId
    ) {

        return buildReview(
                attemptId,
                userId,
                false
        );
    }

    /*
     * =========================================================
     * BUILD REVIEW
     * =========================================================
     *
     * correctFilter:
     *
     * null  -> tất cả
     * true  -> chỉ câu đúng
     * false -> chỉ câu sai / bỏ trống
     */

    private AttemptReviewResponse buildReview(
            Long attemptId,
            Long userId,
            Boolean correctFilter
    ) {

        TestAttempt attempt =
                findSubmittedAttempt(
                        attemptId,
                        userId
                );

        /*
         * Lấy tất cả câu hỏi của Test.
         *
         * Quan trọng:
         * Không chỉ lấy những câu đã answer,
         * vì câu bỏ trống không có row
         * trong test_attempt_answers.
         */
        List<TestQuestion> questions =
                questionRepository
                        .findByTest_IdOrderByQuestionOrderAsc(
                                attempt.getTest().getId()
                        );

        /*
         * Lấy những câu user đã trả lời.
         */
        List<TestAttemptAnswer> answers =
                answerRepository
                        .findByAttempt_IdOrderByQuestion_QuestionOrderAsc(
                                attemptId
                        );

        /*
         * Chuyển:
         *
         * List<TestAttemptAnswer>
         *
         * thành:
         *
         * questionId -> answer
         *
         * để lookup nhanh.
         */
        Map<Long, TestAttemptAnswer> answerByQuestionId =
                answers
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        answer ->
                                                answer
                                                        .getQuestion()
                                                        .getId(),

                                        Function.identity()
                                )
                        );

        List<AttemptReviewQuestionResponse> reviewedQuestions =
                questions
                        .stream()

                        /*
                         * Chuyển mỗi Question thành
                         * Question Review.
                         */
                        .map(
                                question ->
                                        toQuestionReview(
                                                question,
                                                answerByQuestionId.get(
                                                        question.getId()
                                                )
                                        )
                        )

                        /*
                         * ALL:
                         * correctFilter == null
                         *
                         * CORRECT:
                         * correctFilter == true
                         *
                         * WRONG:
                         * correctFilter == false
                         */
                        .filter(
                                review ->
                                        correctFilter == null
                                                ||
                                                review.correct()
                                                        .equals(
                                                                correctFilter
                                                        )
                        )

                        .toList();

        int correctCount =
                attempt.getCorrectCount();

        int wrongCount =
                attempt.getTotalQuestions()
                        - correctCount;

        return new AttemptReviewResponse(
                attempt.getId(),
                attempt.getTest().getId(),
                attempt.getTotalQuestions(),
                correctCount,
                wrongCount,
                reviewedQuestions
        );
    }

    /*
     * =========================================================
     * QUESTION REVIEW
     * =========================================================
     */

    private AttemptReviewQuestionResponse toQuestionReview(
            TestQuestion question,
            TestAttemptAnswer answer
    ) {

        /*
         * Nếu answer == null:
         *
         * User bỏ trống câu này.
         */
        Long selectedOptionId =
                answer == null
                        ? null
                        : answer
                        .getSelectedOption()
                        .getId();

        /*
         * Không trả lời cũng tính là sai.
         */
        boolean isCorrect =
                answer != null
                        &&
                        Boolean.TRUE.equals(
                                answer.getCorrect()
                        );

        List<TestQuestionOption> options =
                optionRepository
                        .findByQuestion_IdOrderByOptionOrderAsc(
                                question.getId()
                        );

        List<AttemptReviewOptionResponse> optionResponses =
                options
                        .stream()
                        .map(
                                option ->
                                        toOptionReview(
                                                option,
                                                selectedOptionId
                                        )
                        )
                        .toList();

        return new AttemptReviewQuestionResponse(
                question.getId(),
                question.getQuestionOrder(),
                question.getContent(),
                selectedOptionId,
                isCorrect,
                optionResponses
        );
    }

    /*
     * =========================================================
     * OPTION REVIEW
     * =========================================================
     */

    private AttemptReviewOptionResponse toOptionReview(
            TestQuestionOption option,
            Long selectedOptionId
    ) {

        boolean selected =
                selectedOptionId != null
                        &&
                        selectedOptionId.equals(
                                option.getId()
                        );

        boolean correct =
                Boolean.TRUE.equals(
                        option.getCorrect()
                );

        return new AttemptReviewOptionResponse(
                option.getId(),
                option.getOptionOrder(),
                option.getContent(),
                selected,
                correct
        );
    }

    /*
     * =========================================================
     * FIND SUBMITTED ATTEMPT
     * =========================================================
     */

    private TestAttempt findSubmittedAttempt(
            Long attemptId,
            Long userId
    ) {

        TestAttempt attempt =
                attemptRepository
                        .findByIdAndUserId(
                                attemptId,
                                userId
                        )
                        .orElseThrow(
                                () ->
                                        new AttemptNotFoundException(
                                                attemptId
                                        )
                        );

        if (
                attempt.getStatus()
                        != TestAttemptStatus.SUBMITTED
        ) {

            throw new AttemptNotSubmittedException();
        }

        return attempt;
    }
}