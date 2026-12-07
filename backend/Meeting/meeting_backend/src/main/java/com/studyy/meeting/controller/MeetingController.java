package com.studyy.meeting.controller;

import com.studyy.meeting.dto.ApiResponse;
import com.studyy.meeting.exception.ForbiddenRoomException;
import com.studyy.meeting.security.GroupMembershipClient;
import com.studyy.meeting.service.LiveKitTokenService;
import com.studyy.meeting.service.RoomPresence;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/meetings")
public class MeetingController {

    public record TokenRequest(
            @NotBlank @Size(max = 64) String room,
            @Size(max = 100) String displayName
    ) {
    }

    private static final java.util.regex.Pattern GROUP_ROOM =
            java.util.regex.Pattern.compile("group-([0-9]{1,18})");

    private final LiveKitTokenService tokens;
    private final GroupMembershipClient groups;
    private final RoomPresence presence;

    public MeetingController(LiveKitTokenService tokens, GroupMembershipClient groups, RoomPresence presence) {
        this.tokens = tokens;
        this.groups = groups;
        this.presence = presence;
    }

    public record RoomView(int count, java.util.List<Long> userIds) {
    }

    /** Số người đang ở trong phòng họp của nhóm (trễ tối đa vài giây); chỉ thành viên nhóm xem được. */
    @GetMapping("/rooms/{groupId}")
    public ResponseEntity<ApiResponse<RoomView>> room(
            @RequestHeader("Authorization") String authorization,
            @PathVariable long groupId
    ) {
        if (!groups.isMember(authorization.substring(7), groupId)) {
            throw new ForbiddenRoomException("Bạn không phải thành viên của nhóm này");
        }
        var users = new java.util.ArrayList<>(presence.inRoom(groupId));
        java.util.Collections.sort(users);
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", new RoomView(users.size(), users)));
    }

    /** Cap token vao phong LiveKit cua nhom; chi thanh vien nhom moi duoc cap. */
    @PostMapping("/token")
    public ResponseEntity<ApiResponse<LiveKitTokenService.Grant>> token(
            Authentication authentication,
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody TokenRequest request
    ) {
        Long userId = Long.valueOf(authentication.getName());
        var m = GROUP_ROOM.matcher(request.room());
        if (!m.matches()) {
            throw new IllegalArgumentException("Chỉ có phòng gọi của nhóm (group-<id>)");
        }
        if (!groups.isMember(authorization.substring(7), Long.parseLong(m.group(1)))) {
            throw new ForbiddenRoomException("Bạn không phải thành viên của nhóm này");
        }
        var grant = tokens.grant(userId, request.room(), request.displayName());
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", grant));
    }
}
