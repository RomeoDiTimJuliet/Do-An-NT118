package com.doan.studyy.features.group;

import static org.junit.Assert.assertEquals;

import com.doan.studyy.features.group.ui.GroupText;

import org.junit.Test;

public class GroupTextTest {

    @Test
    public void showsRoomCountNextToMembersWhenJoinedAndSomeoneIsInRoom() {
        assertEquals("Đồ án (12/50 thành viên, 3 đang họp)",
                GroupText.members("Đồ án", 12, 50, true, 3));
    }

    @Test
    public void hidesRoomCountWhenRoomIsEmpty() {
        assertEquals("Đồ án (12/50 thành viên)", GroupText.members("Đồ án", 12, 50, true, 0));
    }

    @Test
    public void hidesRoomCountWhenNotJoined() {
        assertEquals("Đồ án (12/50 thành viên)", GroupText.members("Đồ án", 12, 50, false, 4));
    }

    @Test
    public void worksWithoutDescription() {
        assertEquals("(1/5 thành viên, 1 đang họp)", GroupText.members("", 1, 5, true, 1));
    }
}
