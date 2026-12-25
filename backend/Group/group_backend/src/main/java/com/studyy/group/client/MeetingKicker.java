package com.studyy.group.client;

/** Báo Meeting service đá một người ra khỏi phòng họp của nhóm (khi bị chủ nhóm chặn). */
public interface MeetingKicker {

    void kick(long groupId, long userId);
}
