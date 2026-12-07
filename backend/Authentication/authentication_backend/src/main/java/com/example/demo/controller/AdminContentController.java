package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.admin.ContentDtos.CardInput;
import com.example.demo.dto.admin.ContentDtos.FlashcardSetCreate;
import com.example.demo.dto.admin.ContentDtos.FlashcardSetDetail;
import com.example.demo.dto.admin.ContentDtos.FlashcardSetRow;
import com.example.demo.dto.admin.ContentDtos.FlashcardSetUpdate;
import com.example.demo.dto.admin.ContentDtos.GroupCreate;
import com.example.demo.dto.admin.ContentDtos.GroupDetail;
import com.example.demo.dto.admin.ContentDtos.GroupRow;
import com.example.demo.dto.admin.ContentDtos.GroupUpdate;
import com.example.demo.dto.admin.ContentDtos.QuestionCreate;
import com.example.demo.dto.admin.ContentDtos.QuestionUpdate;
import com.example.demo.dto.admin.ContentDtos.TestCreate;
import com.example.demo.dto.admin.ContentDtos.TestDetail;
import com.example.demo.dto.admin.ContentDtos.TestRow;
import com.example.demo.dto.admin.ContentDtos.TestUpdate;
import com.example.demo.dto.admin.PageResponse;
import com.example.demo.service.AdminFlashcardService;
import com.example.demo.service.AdminGroupService;
import com.example.demo.service.AdminTestService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Quan tri noi dung: bo flashcard, de kiem tra, nhom hoc.
 * Nam duoi /api/v1/admin/** nen dung chung chuoi bao mat admin (ROLE_ADMIN).
 */
@RestController
@RequestMapping("/api/v1/admin")
public class AdminContentController {

    private final AdminFlashcardService flashcards;
    private final AdminTestService tests;
    private final AdminGroupService groups;

    public AdminContentController(
            AdminFlashcardService flashcards, AdminTestService tests, AdminGroupService groups) {
        this.flashcards = flashcards;
        this.tests = tests;
        this.groups = groups;
    }

    private static <T> ResponseEntity<ApiResponse<T>> ok(String message, T data) {
        return ResponseEntity.ok(new ApiResponse<>(true, message, data));
    }

    private static <T> ResponseEntity<ApiResponse<T>> created(String message, T data) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, message, data));
    }

    // ------------------------------------------------------- flashcard

    @GetMapping("/flashcard-sets")
    public ResponseEntity<ApiResponse<PageResponse<FlashcardSetRow>>> flashcardSets(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ok("Danh sách bộ flashcard", flashcards.list(q, page, size));
    }

    @GetMapping("/flashcard-sets/{id}")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> flashcardSet(@PathVariable long id) {
        return ok("Chi tiết bộ flashcard", flashcards.get(id));
    }

    @PostMapping("/flashcard-sets")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> createFlashcardSet(
            @Valid @RequestBody FlashcardSetCreate request, Authentication auth) {
        return created("Đã tạo bộ flashcard", flashcards.create(request, auth.getName()));
    }

    @PutMapping("/flashcard-sets/{id}")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> updateFlashcardSet(
            @PathVariable long id, @Valid @RequestBody FlashcardSetUpdate request, Authentication auth) {
        return ok("Đã cập nhật bộ flashcard", flashcards.update(id, request, auth.getName()));
    }

    @DeleteMapping("/flashcard-sets/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteFlashcardSet(@PathVariable long id, Authentication auth) {
        flashcards.delete(id, auth.getName());
        return ok("Đã xóa bộ flashcard", null);
    }

    @PostMapping("/flashcard-sets/{id}/cards")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> addCard(
            @PathVariable long id, @Valid @RequestBody CardInput request, Authentication auth) {
        return created("Đã thêm thẻ", flashcards.addCard(id, request, auth.getName()));
    }

    @PutMapping("/flashcard-sets/{id}/cards/{cardId}")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> updateCard(
            @PathVariable long id, @PathVariable long cardId,
            @Valid @RequestBody CardInput request, Authentication auth) {
        return ok("Đã cập nhật thẻ", flashcards.updateCard(id, cardId, request, auth.getName()));
    }

    @DeleteMapping("/flashcard-sets/{id}/cards/{cardId}")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> removeCard(
            @PathVariable long id, @PathVariable long cardId, Authentication auth) {
        return ok("Đã xóa thẻ", flashcards.removeCard(id, cardId, auth.getName()));
    }

    // -------------------------------------------------------------- de

    @GetMapping("/tests")
    public ResponseEntity<ApiResponse<PageResponse<TestRow>>> tests(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ok("Danh sách đề", tests.list(q, page, size));
    }

    @GetMapping("/tests/{id}")
    public ResponseEntity<ApiResponse<TestDetail>> test(@PathVariable long id) {
        return ok("Chi tiết đề", tests.get(id));
    }

    @PostMapping("/tests")
    public ResponseEntity<ApiResponse<TestDetail>> createTest(
            @Valid @RequestBody TestCreate request, Authentication auth) {
        return created("Đã tạo đề", tests.create(request, auth.getName()));
    }

    @PutMapping("/tests/{id}")
    public ResponseEntity<ApiResponse<TestDetail>> updateTest(
            @PathVariable long id, @Valid @RequestBody TestUpdate request, Authentication auth) {
        return ok("Đã cập nhật đề", tests.update(id, request, auth.getName()));
    }

    @DeleteMapping("/tests/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTest(@PathVariable long id, Authentication auth) {
        tests.delete(id, auth.getName());
        return ok("Đã xóa đề", null);
    }

    @PostMapping("/tests/{id}/questions")
    public ResponseEntity<ApiResponse<TestDetail>> addQuestion(
            @PathVariable long id, @Valid @RequestBody QuestionCreate request, Authentication auth) {
        return created("Đã thêm câu hỏi", tests.addQuestion(id, request, auth.getName()));
    }

    @PutMapping("/tests/{id}/questions/{questionId}")
    public ResponseEntity<ApiResponse<TestDetail>> updateQuestion(
            @PathVariable long id, @PathVariable long questionId,
            @Valid @RequestBody QuestionUpdate request, Authentication auth) {
        return ok("Đã cập nhật câu hỏi", tests.updateQuestion(id, questionId, request, auth.getName()));
    }

    @DeleteMapping("/tests/{id}/questions/{questionId}")
    public ResponseEntity<ApiResponse<TestDetail>> removeQuestion(
            @PathVariable long id, @PathVariable long questionId, Authentication auth) {
        return ok("Đã xóa câu hỏi", tests.removeQuestion(id, questionId, auth.getName()));
    }

    // ------------------------------------------------------------ nhom

    @GetMapping("/groups")
    public ResponseEntity<ApiResponse<PageResponse<GroupRow>>> groups(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ok("Danh sách nhóm", groups.list(q, page, size));
    }

    @GetMapping("/groups/{id}")
    public ResponseEntity<ApiResponse<GroupDetail>> group(@PathVariable long id) {
        return ok("Chi tiết nhóm", groups.get(id));
    }

    @PostMapping("/groups")
    public ResponseEntity<ApiResponse<GroupDetail>> createGroup(
            @Valid @RequestBody GroupCreate request, Authentication auth) {
        return created("Đã tạo nhóm", groups.create(request, auth.getName()));
    }

    @PutMapping("/groups/{id}")
    public ResponseEntity<ApiResponse<GroupDetail>> updateGroup(
            @PathVariable long id, @Valid @RequestBody GroupUpdate request, Authentication auth) {
        return ok("Đã cập nhật nhóm", groups.update(id, request, auth.getName()));
    }

    @DeleteMapping("/groups/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteGroup(@PathVariable long id, Authentication auth) {
        groups.delete(id, auth.getName());
        return ok("Đã xóa nhóm", null);
    }

    @DeleteMapping("/groups/{id}/members/{userId}")
    public ResponseEntity<ApiResponse<GroupDetail>> removeMember(
            @PathVariable long id, @PathVariable long userId, Authentication auth) {
        return ok("Đã xóa thành viên", groups.removeMember(id, userId, auth.getName()));
    }

    @DeleteMapping("/groups/{id}/blocks/{userId}")
    public ResponseEntity<ApiResponse<GroupDetail>> unblock(
            @PathVariable long id, @PathVariable long userId, Authentication auth) {
        return ok("Đã bỏ chặn", groups.unblock(id, userId, auth.getName()));
    }
}
