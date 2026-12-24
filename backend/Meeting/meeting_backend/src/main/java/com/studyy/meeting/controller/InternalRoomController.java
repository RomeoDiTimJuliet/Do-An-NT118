package com.studyy.meeting.controller;

import com.studyy.meeting.common.ApiResponse;
import com.studyy.meeting.service.LiveKitRoomClient;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Group service gọi sang khi chủ nhóm chặn một thành viên: đá người đó ra khỏi phòng họp.
 * Chỉ nghe loopback và phải kèm {@code X-Internal-Secret}; để trống secret thì từ chối tất cả.
 */
@RestController
@RequestMapping("/internal/rooms")
public class InternalRoomController {

    private final LiveKitRoomClient livekit;
    private final byte[] secret;

    public InternalRoomController(
            LiveKitRoomClient livekit,
            @Value("${app.internal.secret:}") String secret
    ) {
        this.livekit = livekit;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/{groupId}/kick/{userId}")
    public ResponseEntity<ApiResponse<Void>> kick(
            @PathVariable long groupId,
            @PathVariable long userId,
            @RequestHeader(value = "X-Internal-Secret", required = false) String provided
    ) {
        if (secret.length == 0 || provided == null
                || !MessageDigest.isEqual(secret, provided.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, "Forbidden", null));
        }
        livekit.removeParticipant("group-" + groupId, String.valueOf(userId));
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", null));
    }
}
