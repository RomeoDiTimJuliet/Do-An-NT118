package com.studyy.study.controller;

import com.studyy.study.dto.ApiResponse;
import com.studyy.study.dto.StartStudySessionRequest;
import com.studyy.study.dto.StudySessionResponse;
import com.studyy.study.service.OutsideStudyService;
import com.studyy.study.service.StudySessionService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/study-sessions")
public class StudySessionController {

    private final StudySessionService studySessionService;
    private final OutsideStudyService outsideStudyService;

    public StudySessionController(
            StudySessionService studySessionService,
            OutsideStudyService outsideStudyService
    ) {
        this.studySessionService = studySessionService;
        this.outsideStudyService = outsideStudyService;
    }

    @PostMapping("/start")
    public ResponseEntity<ApiResponse<StudySessionResponse>> startSession(
            Authentication authentication,
            @Valid @RequestBody StartStudySessionRequest request
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                studySessionService.startSession(
                        userId,
                        request.activityType()
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Bắt đầu phiên học thành công",
                        response
                )
        );
    }

    @PostMapping("/{sessionId}/end")
    public ResponseEntity<ApiResponse<StudySessionResponse>> endSession(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                studySessionService.endSession(sessionId, userId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Kết thúc phiên học thành công",
                        response
                )
        );
    }

    /**
     * Client bao "toi van dang hoc".
     *
     * <p>Goi moi 30-60 giay khi app con mo. Neu app bi kill / mat mang / het
     * pin, server dung moc heartbeat cuoi cung de chot thoi gian thay vi
     * cong den luc nguoi dung mo lai app.
     *
     * <p>Idempotent: goi lai nhieu lan vo hai; phien da ket thuc thi tra lai
     * trang thai cuoi cung chu khong bao loi.
     */
    @PostMapping("/{sessionId}/heartbeat")
    public ResponseEntity<ApiResponse<StudySessionResponse>> heartbeat(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {

        Long userId = getCurrentUserId(authentication);

        StudySessionResponse response =
                studySessionService.heartbeat(sessionId, userId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        "Đã ghi nhận heartbeat",
                        response
                )
        );
    }

    /**
     * Heartbeat cho phien dang hoat dong cua user (client khong nho id).
     *
     * <p>Tra 204 khi khong co phien — day la trang thai binh thuong, khong
     * phai loi. Truoc day endpoint nay tra 400 khi khong co phien, khien
     * client poll dinh ky nhan 400 lien tuc.
     */
    @PostMapping("/active/heartbeat")
    public ResponseEntity<ApiResponse<StudySessionResponse>> heartbeatActive(
            Authentication authentication
    ) {

        Long userId = getCurrentUserId(authentication);

        Optional<StudySessionResponse> response =
                studySessionService.heartbeatActive(userId);

        return response
                .map(body -> ResponseEntity.ok(
                        new ApiResponse<>(
                                true,
                                "Đã ghi nhận heartbeat",
                                body
                        )
                ))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /**
     * Phien dang hoat dong.
     *
     * <p>204 khi khong co phien (binh thuong), 200 + data khi co.
     */
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<StudySessionResponse>> getActiveSession(
            Authentication authentication
    ) {

        Long userId = getCurrentUserId(authentication);

        Optional<StudySessionResponse> response =
                studySessionService.findActiveSession(userId);

        return response
                .map(body -> ResponseEntity.ok(
                        new ApiResponse<>(
                                true,
                                "Lấy phiên học đang hoạt động thành công",
                                body
                        )
                ))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    private Long getCurrentUserId(Authentication authentication) {
        return Long.valueOf(authentication.getName());
    }
}
