package com.doan.studyy.data.model;

import static org.junit.Assert.assertEquals;

import com.google.gson.Gson;

import org.junit.Test;

public class MeetingRoomInfoTest {

    private static MeetingRoomInfo room(String json) {
        return new Gson().fromJson(json, MeetingRoomInfo.class);
    }

    @Test
    public void countsPeopleFromServer() {
        MeetingRoomInfo info = room("{\"count\":2,\"userIds\":[5,9]}");
        assertEquals(2, info.getCount());
        assertEquals(2, info.effectiveCount(7L, false));
    }

    @Test
    public void justJoinedCountsMeImmediately() {
        MeetingRoomInfo info = room("{\"count\":1,\"userIds\":[5]}");
        assertEquals(2, info.effectiveCount(7L, true));
    }

    @Test
    public void justLeftDropsMeImmediatelyBeforeServerCatchesUp() {
        MeetingRoomInfo info = room("{\"count\":2,\"userIds\":[5,7]}");
        assertEquals(1, info.effectiveCount(7L, false));
    }

    @Test
    public void alreadyCountedIsNotDoubled() {
        MeetingRoomInfo info = room("{\"count\":1,\"userIds\":[7]}");
        assertEquals(1, info.effectiveCount(7L, true));
    }

    @Test
    public void fallsBackToPlainCountWhenServerSendsNoIds() {
        assertEquals(3, room("{\"count\":3}").effectiveCount(7L, false));
    }
}
