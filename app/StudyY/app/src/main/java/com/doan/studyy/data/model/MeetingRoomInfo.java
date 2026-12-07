package com.doan.studyy.data.model;

import com.google.gson.annotations.SerializedName;

/** Số người đang ở trong phòng họp của nhóm, khớp {@code MeetingController.RoomView}. */
public final class MeetingRoomInfo {

    @SerializedName("count")
    private int count;

    public int getCount() {
        return Math.max(0, count);
    }
}
