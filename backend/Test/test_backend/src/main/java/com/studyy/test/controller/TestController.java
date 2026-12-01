package com.studyy.test.controller;

import com.studyy.test.dto.request.CreateTestRequest;
import com.studyy.test.dto.request.UpdateTestRequest;
import com.studyy.test.dto.response.StudyTestResponse;
import com.studyy.test.security.AuthenticatedUser;
import com.studyy.test.service.StudyTestService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tests")
public class TestController {

    private final StudyTestService studyTestService;

    public TestController(
            StudyTestService studyTestService
    ) {
        this.studyTestService =
                studyTestService;
    }

    @PostMapping
    public ResponseEntity<StudyTestResponse> createTest(

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            CreateTestRequest request
    ) {

        StudyTestResponse response =
                studyTestService.createTest(
                        user.userId(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{testId}")
    public StudyTestResponse getOwnedTest(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return studyTestService.getOwnedTest(
                testId,
                user.userId()
        );
    }

    @PatchMapping("/{testId}")
    public StudyTestResponse updateTest(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user,

            @Valid
            @RequestBody
            UpdateTestRequest request
    ) {

        return studyTestService.updateTest(
                testId,
                user.userId(),
                request
        );
    }

    @DeleteMapping("/{testId}")
    public ResponseEntity<Void> deleteTest(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        studyTestService.deleteTest(
                testId,
                user.userId()
        );

        return ResponseEntity
                .noContent()
                .build();
    }

    @PostMapping("/{testId}/publish")
    public StudyTestResponse publishTest(

            @PathVariable
            Long testId,

            @AuthenticationPrincipal
            AuthenticatedUser user
    ) {

        return studyTestService.publishTest(
                testId,
                user.userId()
        );
    }
}