package com.studyy.test.controller;

import com.studyy.test.dto.request.CreateOptionRequest;
import com.studyy.test.dto.request.CreateQuestionRequest;
import com.studyy.test.dto.request.UpdateOptionRequest;
import com.studyy.test.dto.request.UpdateQuestionRequest;
import com.studyy.test.dto.response.OptionResponse;
import com.studyy.test.dto.response.QuestionResponse;
import com.studyy.test.security.AuthenticatedUser;
import com.studyy.test.service.TestQuestionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tests/{testId}/questions")
public class TestQuestionController {

    private final TestQuestionService questionService;

    public TestQuestionController(
            TestQuestionService questionService
    ) {
        this.questionService = questionService;
    }

    /*
     * =========================================================
     * GET QUESTIONS FOR OWNER
     * =========================================================
     */

    @GetMapping
    public List<QuestionResponse> getQuestions(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return questionService
                .getQuestionsForOwner(
                        testId,
                        user.userId()
                );
    }

    /*
     * =========================================================
     * ADD QUESTION
     * =========================================================
     */

    @PostMapping
    public ResponseEntity<QuestionResponse> addQuestion(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            CreateQuestionRequest request
    ) {

        QuestionResponse response =
                questionService.addQuestion(
                        testId,
                        user.userId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    /*
     * =========================================================
     * UPDATE QUESTION
     * =========================================================
     */

    @PatchMapping("/{questionId}")
    public QuestionResponse updateQuestion(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            UpdateQuestionRequest request
    ) {

        return questionService.updateQuestion(
                testId,
                questionId,
                user.userId(),
                request
        );
    }

    /*
     * =========================================================
     * DELETE QUESTION
     * =========================================================
     */

    @DeleteMapping("/{questionId}")
    public ResponseEntity<Void> deleteQuestion(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        questionService.deleteQuestion(
                testId,
                questionId,
                user.userId()
        );

        return ResponseEntity
                .noContent()
                .build();
    }

    /*
     * =========================================================
     * ADD OPTION
     * =========================================================
     */

    @PostMapping("/{questionId}/options")
    public ResponseEntity<OptionResponse> addOption(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            CreateOptionRequest request
    ) {

        OptionResponse response =
                questionService.addOption(
                        testId,
                        questionId,
                        user.userId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    /*
     * =========================================================
     * UPDATE OPTION
     * =========================================================
     */

    @PatchMapping(
            "/{questionId}/options/{optionId}"
    )
    public OptionResponse updateOption(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @PathVariable
            Long optionId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            UpdateOptionRequest request
    ) {

        return questionService.updateOption(
                testId,
                questionId,
                optionId,
                user.userId(),
                request
        );
    }

    /*
     * =========================================================
     * DELETE OPTION
     * =========================================================
     */

    @DeleteMapping(
            "/{questionId}/options/{optionId}"
    )
    public ResponseEntity<Void> deleteOption(

            @PathVariable
            Long testId,

            @PathVariable
            Long questionId,

            @PathVariable
            Long optionId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        questionService.deleteOption(
                testId,
                questionId,
                optionId,
                user.userId()
        );

        return ResponseEntity
                .noContent()
                .build();
    }
}