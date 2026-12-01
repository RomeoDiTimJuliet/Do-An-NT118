package com.studyy.test.controller;

import com.studyy.test.dto.response.PublicTestDetailResponse;
import com.studyy.test.dto.response.TestSummaryResponse;
import com.studyy.test.service.PublicTestService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/public/tests")
public class PublicTestController {

    private final PublicTestService publicTestService;

    public PublicTestController(
            PublicTestService publicTestService
    ) {
        this.publicTestService =
                publicTestService;
    }

    @GetMapping
    public Page<TestSummaryResponse> searchTests(
            @RequestParam(
                    name = "q",
                    required = false,
                    defaultValue = ""
            )
            String keyword,

            Pageable pageable
    ) {

        return publicTestService.searchByTitle(
                keyword,
                pageable
        );
    }

    @GetMapping("/{testId}")
    public PublicTestDetailResponse getTestById(
            @PathVariable
            Long testId
    ) {

        return publicTestService.getById(
                testId
        );
    }

    @GetMapping("/code/{code}")
    public PublicTestDetailResponse getTestByCode(
            @PathVariable
            String code
    ) {

        return publicTestService.getByCode(
                code
        );
    }
}