package com.doan.studyy.features.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.notifications.tracking.GroupPush;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class GroupPushTest {

    private static Map<String, String> data(String... kv) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }

    @Test
    public void recognisesOnlyGroupTypes() {
        assertTrue(GroupPush.isGroupType("group_message"));
        assertTrue(GroupPush.isGroupType("group_call_cancel"));
        assertFalse(GroupPush.isGroupType("flashcard"));
        assertFalse(GroupPush.isGroupType(null));
    }

    @Test
    public void cancelTypesAreCancels() {
        assertTrue(GroupPush.isCancel("group_message_cancel"));
        assertTrue(GroupPush.isCancel("group_call_cancel"));
        assertFalse(GroupPush.isCancel("group_call"));
        assertFalse(GroupPush.isCancel("group_message"));
    }

    @Test
    public void parsesIdsAndIgnoresGarbage() {
        assertEquals(12L, GroupPush.groupId(data("groupId", "12")));
        assertEquals(0L, GroupPush.groupId(data("groupId", "abc")));
        assertEquals(0L, GroupPush.groupId(null));
        assertEquals(7L, GroupPush.messageId(data("messageId", " 7 ")));
        assertEquals(3, GroupPush.count(data("count", "3")));
        assertEquals(0, GroupPush.count(data("count", "-4")));
    }

    @Test
    public void callIdIsStablePerGroupSoUpdatesReplaceTheOldOne() {
        assertEquals(GroupPush.callNotificationId(5), GroupPush.callNotificationId(5));
        assertNotEquals(GroupPush.callNotificationId(5), GroupPush.callNotificationId(6));
    }

    @Test
    public void messageIdIsStablePerMessageSoRecallCanRemoveIt() {
        assertEquals(GroupPush.messageNotificationId(5, 100), GroupPush.messageNotificationId(5, 100));
        assertNotEquals(GroupPush.messageNotificationId(5, 100), GroupPush.messageNotificationId(5, 101));
        assertNotEquals(GroupPush.messageNotificationId(5, 100), GroupPush.callNotificationId(5));
    }

    @Test
    public void callBodyMentionsGroupAndHeadcount() {
        assertEquals("Nhóm Toán đang có 3 người trong phòng. Tham gia ngay!", GroupPush.callBody("Toán", 3));
        assertEquals("Có người đang chờ trong phòng họp của nhóm Toán. Tham gia ngay!", GroupPush.callBody(" Toán ", 1));
        assertEquals("Nhóm của bạn đang có 2 người trong phòng. Tham gia ngay!", GroupPush.callBody(null, 2));
    }

    @Test
    public void messageBodyShowsSenderAndText() {
        assertEquals("An: xin chào", GroupPush.messageBody("An", "xin chào"));
        assertEquals("Thành viên: hi", GroupPush.messageBody(null, "hi"));
        assertEquals("An", GroupPush.messageBody("An", "  "));
    }

    @Test
    public void blockedIsAGroupTypeButNotACancel() {
        assertTrue(GroupPush.isGroupType("group_blocked"));
        assertFalse(GroupPush.isCancel("group_blocked"));
    }

    @Test
    public void parsesGroupIdFromRoomName() {
        assertEquals(12L, GroupPush.groupIdOfRoom("group-12"));
        assertEquals(0L, GroupPush.groupIdOfRoom("group-x"));
        assertEquals(0L, GroupPush.groupIdOfRoom("other-5"));
        assertEquals(0L, GroupPush.groupIdOfRoom(null));
    }
}
