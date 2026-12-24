package com.studyy.meeting.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class MeetingDTO {

    private MeetingDTO() {
    }

    public record TokenRequest(
            @NotBlank @Size(max = 64) String room,
            @Size(max = 100) String displayName
    ) {
    }

    public record RoomView(int count, List<Long> userIds) {
    }

    public record Grant(String url, String token, String room, String identity) {
    }
}
