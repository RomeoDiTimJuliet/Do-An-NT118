package com.studyy.group.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class GroupDTO {

    private GroupDTO() {}

    // Groups

    public record CreateGroupRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            @Min(2) @Max(50) Integer maxMembers,
            @Size(max = 50) String password,
            @Size(max = 100) String displayName
    ) {
    }

    /** Only members receive the invitation code. */
    public record GroupView(
            long id,
            String code,
            String name,
            String description,
            int maxMembers,
            long memberCount,
            boolean hasPassword,
            boolean joined,
            String role,
            Instant createdAt,
            /** Đang bị chủ nhóm chặn khỏi nhóm này (đúng ở màn chi tiết nhóm). */
            boolean blocked
    ) {
    }

    // Members

    public record JoinRequest(
            @Size(max = 50) String password,
            @Size(max = 100) String displayName
    ) {
    }

    public record JoinByCodeRequest(
            @NotBlank @Size(max = 16) String code,
            @Size(max = 50) String password,
            @Size(max = 100) String displayName
    ) {
    }

    public record MemberView(
            long userId,
            String displayName,
            String role,
            Instant joinedAt,
            boolean me
    ) {
    }

    // Blocks

    public record BlockRequest(@NotNull Long userId) {
    }

    public record BlockView(long userId, String userName, Instant blockedAt) {
    }

    // Messages

    public record SendMessageRequest(@NotBlank @Size(max = 2000) String content) {
    }

    public record MessageView(
            long id,
            long senderUserId,
            String senderName,
            String content,
            Instant createdAt,
            boolean mine,
            boolean deleted,
            String attachmentName,
            String attachmentType,
            Integer attachmentSize
    ) {
    }

    // Devices

    public record DeviceRequest(@NotBlank @Size(max = 512) String token) {
    }
}
