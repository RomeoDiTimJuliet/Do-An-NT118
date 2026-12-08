package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.admin.ContentDtos.CardBulk;
import com.example.demo.dto.admin.ContentDtos.CardImportPreview;
import com.example.demo.dto.admin.ContentDtos.CardInput;
import com.example.demo.dto.admin.ContentDtos.ImageUrlRequest;
import com.example.demo.dto.admin.ContentDtos.OptionInput;
import com.example.demo.dto.admin.ContentDtos.ParsedQuestion;
import com.example.demo.dto.admin.ContentDtos.QuestionBulk;
import com.example.demo.dto.admin.ContentDtos.TestImportPreview;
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
import com.example.demo.service.AdminFlashcardImportParser;
import com.example.demo.service.AdminFlashcardService;
import com.example.demo.service.AdminTestImportParser;
import com.example.demo.service.AdminGroupService;
import com.example.demo.service.AdminOverviewService;
import com.example.demo.service.AdminTestService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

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
    private final AdminOverviewService overview;

    public AdminContentController(
            AdminFlashcardService flashcards, AdminTestService tests, AdminGroupService groups,
            AdminOverviewService overview) {
        this.flashcards = flashcards;
        this.tests = tests;
        this.groups = groups;
        this.overview = overview;
    }

    /** Số liệu cho các biểu đồ ở màn Tổng quan. */
    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<com.example.demo.dto.admin.OverviewStats>> overview() {
        return ok("OK", overview.overview());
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

    /** {@code userId} bo trong = "StudyY Official". Cac the co the kem URL anh (tai ve, cat vuong). */
    @PostMapping("/flashcard-sets")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> createFlashcardSet(
            @Valid @RequestBody FlashcardSetCreate request, Authentication auth) {
        var made = flashcards.create(request, auth.getName());
        List<String> warnings = request.cards() == null ? List.of()
                : flashcards.attachImages(made.cardIds(), request.cards());
        return created("Đã tạo bộ flashcard", flashcards.get(made.setId()).withWarnings(warnings));
    }

    /** Doc tep .txt/.md/.csv (body la byte tep) thanh danh sach the de xem lai truoc khi luu. */
    @PostMapping("/flashcard-sets/import-preview")
    public ResponseEntity<ApiResponse<CardImportPreview>> previewFlashcardImport(
            @RequestParam String filename, HttpServletRequest request) throws IOException {
        byte[] body;
        List<CardInput> cards;
        try {
            body = readBody(request, AdminFlashcardImportParser.MAX_BYTES);
            cards = AdminFlashcardImportParser.parse(filename, body);
        } catch (IOException e) {
            throw new IllegalArgumentException(e.getMessage() == null ? "Không đọc được tệp" : e.getMessage());
        }
        return ok("Đã đọc " + cards.size() + " thẻ", new CardImportPreview(cards, extension(filename)));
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
        return addCards(id, new CardBulk(List.of(request)), auth);
    }

    /** Them nhieu the mot lan (nhap tu tep), kem anh theo URL. */
    @PostMapping("/flashcard-sets/{id}/cards/bulk")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> addCards(
            @PathVariable long id, @Valid @RequestBody CardBulk request, Authentication auth) {
        var made = flashcards.addCards(id, request.cards(), auth.getName());
        List<String> warnings = flashcards.attachImages(made.cardIds(), request.cards());
        return created("Đã thêm " + request.cards().size() + " thẻ", flashcards.get(id).withWarnings(warnings));
    }

    @PutMapping("/flashcard-sets/{id}/cards/{cardId}")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> updateCard(
            @PathVariable long id, @PathVariable long cardId,
            @Valid @RequestBody CardInput request, Authentication auth) {
        FlashcardSetDetail detail = flashcards.updateCard(id, cardId, request, auth.getName());
        List<String> warnings = flashcards.attachImages(List.of(cardId, cardId),
                List.of(new CardInput(request.term(), request.definition(), request.frontImage(), null),
                        new CardInput(request.term(), request.definition(), null, request.backImage())));
        return ok("Đã cập nhật thẻ", warnings.isEmpty() ? flashcards.get(id) : flashcards.get(id).withWarnings(warnings));
    }

    /** Xem anh da luu cua the (JPEG vuong). */
    @GetMapping("/flashcard-sets/{id}/cards/{cardId}/image/{side}")
    public ResponseEntity<byte[]> cardImage(
            @PathVariable long id, @PathVariable long cardId, @PathVariable String side) {
        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.IMAGE_JPEG)
                .header("Cache-Control", "no-store")
                .body(flashcards.image(id, cardId, side));
    }

    /** Tai anh len: body la byte anh (JPEG, PNG, GIF, BMP, WebP, TIFF...). Server cat vuong chinh giua. */
    @PutMapping("/flashcard-sets/{id}/cards/{cardId}/image/{side}")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> uploadCardImage(
            @PathVariable long id, @PathVariable long cardId, @PathVariable String side,
            HttpServletRequest request, Authentication auth) throws IOException {
        byte[] body = readBody(request, 15 * 1024 * 1024);
        return ok("Đã cập nhật ảnh", flashcards.setImage(id, cardId, side, body, auth.getName()));
    }

    /** Lay anh tu URL (http/https). */
    @PostMapping("/flashcard-sets/{id}/cards/{cardId}/image/{side}/url")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> cardImageFromUrl(
            @PathVariable long id, @PathVariable long cardId, @PathVariable String side,
            @Valid @RequestBody ImageUrlRequest request, Authentication auth) {
        return ok("Đã cập nhật ảnh",
                flashcards.setImageFromUrl(id, cardId, side, request.url(), auth.getName()));
    }

    @DeleteMapping("/flashcard-sets/{id}/cards/{cardId}/image/{side}")
    public ResponseEntity<ApiResponse<FlashcardSetDetail>> deleteCardImage(
            @PathVariable long id, @PathVariable long cardId, @PathVariable String side, Authentication auth) {
        return ok("Đã xóa ảnh", flashcards.removeImage(id, cardId, side, auth.getName()));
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

    /** Doc tep .csv/.tsv/.txt/.xlsx/.docx/.pdf thanh danh sach cau hoi de xem lai truoc khi luu. */
    @PostMapping("/tests/import-preview")
    public ResponseEntity<ApiResponse<TestImportPreview>> previewTestImport(
            @RequestParam String filename, HttpServletRequest request) throws IOException {
        AdminTestImportParser.ParseResult parsed;
        try {
            byte[] body = readBody(request, AdminTestImportParser.MAX_FILE_BYTES);
            parsed = AdminTestImportParser.parse(body, filename);
        } catch (IOException e) {
            throw new IllegalArgumentException(e.getMessage() == null ? "Không đọc được tệp" : e.getMessage());
        }
        List<ParsedQuestion> questions = new ArrayList<>();
        for (AdminTestImportParser.Item item : parsed.getQuestions()) {
            questions.add(toParsed(item));
        }
        return ok("Đã đọc " + questions.size() + " câu hỏi",
                new TestImportPreview(questions, parsed.getSkippedRows(), parsed.getFormat()));
    }

    /** Them nhieu cau hoi mot lan (tat ca hoac khong). */
    @PostMapping("/tests/{id}/questions/bulk")
    public ResponseEntity<ApiResponse<TestDetail>> addQuestions(
            @PathVariable long id, @Valid @RequestBody QuestionBulk request, Authentication auth) {
        return created("Đã thêm " + request.questions().size() + " câu hỏi",
                tests.addQuestions(id, request.questions(), auth.getName()));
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

    // ------------------------------------------------------------ tien ich

    private static byte[] readBody(HttpServletRequest request, int maxBytes) throws IOException {
        if (request.getContentLengthLong() > maxBytes) {
            throw new IllegalArgumentException("Tệp tối đa " + (maxBytes / (1024 * 1024)) + " MB");
        }
        // Doc toi da MAX+1 byte: du de phat hien tep qua lon ma khong nap het vao RAM.
        byte[] body = request.getInputStream().readNBytes(maxBytes + 1);
        if (body.length > maxBytes) {
            throw new IllegalArgumentException("Tệp tối đa " + (maxBytes / (1024 * 1024)) + " MB");
        }
        return body;
    }

    private static String extension(String filename) {
        int dot = filename == null ? -1 : filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
    }

    private static ParsedQuestion toParsed(AdminTestImportParser.Item item) {
        String[] texts = {item.getChoiceA(), item.getChoiceB(), item.getChoiceC(), item.getChoiceD()};
        int correct = AdminTestImportParser.letterToIndex(item.getCorrectAnswer());
        List<OptionInput> options = new ArrayList<>();
        for (int i = 0; i < texts.length; i++) {
            if (texts[i] != null && !texts[i].isBlank()) {
                options.add(new OptionInput(texts[i].trim(), i == correct));
            }
        }
        return new ParsedQuestion(item.getQuestionTitle(), options);
    }
}
