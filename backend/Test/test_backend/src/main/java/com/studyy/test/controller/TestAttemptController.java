package com.studyy.test.controller;

import com.studyy.test.dto.request.SaveAnswerRequest;
import com.studyy.test.dto.response.AttemptAnswerResponse;
import com.studyy.test.dto.response.AttemptResultResponse;
import com.studyy.test.dto.response.AttemptStartResponse;
import com.studyy.test.security.AuthenticatedUser;
import com.studyy.test.service.TestAttemptService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class TestAttemptController {

    private final TestAttemptService attemptService;

    public TestAttemptController(
            TestAttemptService attemptService
    ) {
        this.attemptService = attemptService;
    }

    /*
     * =========================================================
     * START / RESUME ATTEMPT
     * =========================================================
     */

    @PostMapping(
            "/tests/{testId}/attempts"
    )
    public ResponseEntity<AttemptStartResponse> startAttempt(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        AttemptStartResponse response =
                attemptService.startAttempt(
                        testId,
                        user.userId()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    /*
     * =========================================================
     * SAVE / CHANGE ANSWER
     * =========================================================
     */

    @PutMapping(
            "/attempts/{attemptId}/answer"
    )
    public AttemptAnswerResponse saveAnswer(

            @PathVariable
            Long attemptId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            SaveAnswerRequest request
    ) {

        return attemptService.saveAnswer(
                attemptId,
                user.userId(),
                request
        );
    }

    /*
     * =========================================================
     * SUBMIT ATTEMPT
     * =========================================================
     */

    @PostMapping(
            "/attempts/{attemptId}/submit"
    )
    public AttemptResultResponse submitAttempt(

            @PathVariable
            Long attemptId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return attemptService.submitAttempt(
                attemptId,
                user.userId()
        );
    }

    /*
     * =========================================================
     * GET RESULT
     * =========================================================
     */

    @GetMapping(
            "/attempts/{attemptId}/result"
    )
    public AttemptResultResponse getResult(

            @PathVariable
            Long attemptId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return attemptService.getResult(
                attemptId,
                user.userId()
        );
    }
}