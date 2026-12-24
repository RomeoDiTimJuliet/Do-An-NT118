package com.studyy.group.dto;

import java.util.List;

public final class InternalRoomDTO {

    private InternalRoomDTO() {}

    public record RoomState(List<Long> userIds) {
    }
}
