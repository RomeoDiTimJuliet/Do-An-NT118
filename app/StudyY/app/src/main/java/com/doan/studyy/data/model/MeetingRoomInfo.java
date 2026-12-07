package com.doan.studyy.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Người đang ở trong phòng họp của nhóm, khớp {@code MeetingController.RoomView}. */
public final class MeetingRoomInfo {

    @SerializedName("count")
    private int count;

    @SerializedName("userIds")
    private List<Long> userIds;

    public int getCount() {
        return Math.max(0, count);
    }

    /**
     * Số người đang họp, hiệu chỉnh theo máy mình: server cập nhật trễ vài giây, nên vừa rời
     * phòng thì loại mình ra ngay, vừa vào thì tính mình vào ngay.
     */
    public int effectiveCount(long me, boolean inCallHere) {
        if (userIds == null) {
            return getCount();
        }
        Set<Long> people = new HashSet<>(userIds);
        if (inCallHere) {
            people.add(me);
        } else {
            people.remove(me);
        }
        return people.size();
    }
}
