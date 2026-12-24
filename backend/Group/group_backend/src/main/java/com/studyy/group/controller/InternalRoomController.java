package com.studyy.group.controller;

import com.studyy.group.common.ApiResponse;
import com.studyy.group.dto.InternalRoomDTO.RoomState;
import com.studyy.group.push.GroupNotifier;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.List;

/**
 * Meeting service báo "ai đang ở trong phòng họp của nhóm". Chỉ nghe loopback và phải kèm
 * {@code X-Internal-Secret}; để trống secret thì từ chối tất cả.
 */
@RestController
@RequestMapping("/internal/rooms")
public class InternalRoomController {

    private final GroupNotifier notifier;
    private final byte[] secret;

    public InternalRoomController(
            GroupNotifier notifier,
            @Value("${app.internal.secret:}") String secret
    ) {
        this.notifier = notifier;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping("/{groupId}")
    public ResponseEntity<ApiResponse<Void>> update(
            @PathVariable long groupId,
            @RequestHeader(value = "X-Internal-Secret", required = false) String provided,
            @RequestBody RoomState state
    ) {
        if (secret.length == 0 || provided == null
                || !MessageDigest.isEqual(secret, provided.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new ApiResponse<>(false, "Forbidden", null));
        }
        notifier.roomChanged(groupId, new HashSet<>(state.userIds() == null ? List.of() : state.userIds()));
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", null));
    }
}
