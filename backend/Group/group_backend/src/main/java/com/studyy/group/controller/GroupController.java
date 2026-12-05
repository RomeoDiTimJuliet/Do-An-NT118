package com.studyy.group.controller;

import com.studyy.group.dto.ApiResponse;
import com.studyy.group.dto.GroupDtos.BlockRequest;
import com.studyy.group.dto.GroupDtos.BlockView;
import com.studyy.group.dto.GroupDtos.CreateGroupRequest;
import com.studyy.group.dto.GroupDtos.GroupView;
import com.studyy.group.dto.GroupDtos.JoinByCodeRequest;
import com.studyy.group.dto.GroupDtos.JoinRequest;
import com.studyy.group.dto.GroupDtos.MemberView;
import com.studyy.group.dto.GroupDtos.MessageView;
import com.studyy.group.dto.GroupDtos.SendMessageRequest;
import com.studyy.group.service.GroupService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/groups")
public class GroupController {

    private final GroupService service;

    public GroupController(GroupService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<GroupView>> create(
            Authentication auth, @Valid @RequestBody CreateGroupRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ok("Đã tạo nhóm", service.create(uid(auth), req)));
    }

    @GetMapping
    public ApiResponse<List<GroupView>> list(
            Authentication auth,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(required = false) String q) {
        return ok("OK", service.list(uid(auth), mine, q));
    }

    @GetMapping("/{id}")
    public ApiResponse<GroupView> get(Authentication auth, @PathVariable long id) {
        return ok("OK", service.get(uid(auth), id));
    }

    /** Xem truoc nhom tu ma moi (chua tham gia). */
    @GetMapping("/code/{code}")
    public ApiResponse<GroupView> byCode(Authentication auth, @PathVariable String code) {
        return ok("OK", service.getByCode(uid(auth), code));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication auth, @PathVariable long id) {
        service.delete(uid(auth), id);
        return ok("Đã xóa nhóm", null);
    }

    @PostMapping("/{id}/join")
    public ApiResponse<GroupView> join(
            Authentication auth, @PathVariable long id, @Valid @RequestBody(required = false) JoinRequest req) {
        JoinRequest body = req == null ? new JoinRequest(null, null) : req;
        return ok("Đã tham gia nhóm", service.join(uid(auth), id, body.password(), body.displayName()));
    }

    @PostMapping("/join-by-code")
    public ApiResponse<GroupView> joinByCode(Authentication auth, @Valid @RequestBody JoinByCodeRequest req) {
        return ok("Đã tham gia nhóm",
                service.joinByCode(uid(auth), req.code(), req.password(), req.displayName()));
    }

    @PostMapping("/{id}/leave")
    public ApiResponse<Void> leave(Authentication auth, @PathVariable long id) {
        service.leave(uid(auth), id);
        return ok("Đã rời nhóm", null);
    }

    @GetMapping("/{id}/members")
    public ApiResponse<List<MemberView>> members(Authentication auth, @PathVariable long id) {
        return ok("OK", service.members(uid(auth), id));
    }

    @GetMapping("/{id}/blocks")
    public ApiResponse<List<BlockView>> blocks(Authentication auth, @PathVariable long id) {
        return ok("OK", service.blocks(uid(auth), id));
    }

    @PostMapping("/{id}/blocks")
    public ApiResponse<Void> block(
            Authentication auth, @PathVariable long id, @Valid @RequestBody BlockRequest req) {
        service.block(uid(auth), id, req.userId());
        return ok("Đã chặn", null);
    }

    @DeleteMapping("/{id}/blocks/{userId}")
    public ApiResponse<Void> unblock(Authentication auth, @PathVariable long id, @PathVariable long userId) {
        service.unblock(uid(auth), id, userId);
        return ok("Đã bỏ chặn", null);
    }

    /** {@code after}: id tin cuoi da co, de lay tin moi (polling). */
    @GetMapping("/{id}/messages")
    public ApiResponse<List<MessageView>> messages(
            Authentication auth, @PathVariable long id, @RequestParam(required = false) Long after) {
        return ok("OK", service.messages(uid(auth), id, after));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<ApiResponse<MessageView>> send(
            Authentication auth, @PathVariable long id, @Valid @RequestBody SendMessageRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ok("Đã gửi", service.send(uid(auth), id, req.content())));
    }

    private static long uid(Authentication auth) {
        return Long.parseLong(auth.getName());
    }

    private static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data);
    }
}
