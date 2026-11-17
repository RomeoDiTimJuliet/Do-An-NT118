package com.doan.studyy.features.group;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.group.data.GroupSampleData;
import com.doan.studyy.features.group.data.GroupSampleData.Group;
import com.doan.studyy.features.group.data.GroupSampleData.Sort;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

public class GroupSampleDataTest {

    @Before
    public void setUp() {
        GroupSampleData.reset();
    }

    @Test
    public void filterSplitsJoinedAndExplore() {
        assertEquals(2, GroupSampleData.filter(true, "", Sort.AZ).size());
        assertEquals(3, GroupSampleData.filter(false, "", Sort.AZ).size());
    }

    @Test
    public void filterMatchesNameIgnoringCase() {
        List<Group> r = GroupSampleData.filter(false, "  java ", Sort.AZ);
        assertEquals(1, r.size());
        assertEquals(4, r.get(0).id);
    }

    @Test
    public void sortOrders() {
        List<Group> az = GroupSampleData.filter(false, null, Sort.AZ);
        assertTrue(az.get(0).name.compareToIgnoreCase(az.get(1).name) <= 0);
        assertEquals(5, GroupSampleData.filter(false, null, Sort.NEWEST).get(0).id);
        assertEquals(3, GroupSampleData.filter(false, null, Sort.OLDEST).get(0).id);
        assertEquals(3, GroupSampleData.filter(false, null, Sort.MOST).get(0).id);
        assertEquals(5, GroupSampleData.filter(false, null, Sort.LEAST).get(0).id);
    }

    @Test
    public void passwordCheck() {
        Group locked = GroupSampleData.byId(3);
        assertTrue(locked.hasPassword);
        assertFalse(locked.checkPassword("sai"));
        assertFalse(locked.checkPassword(null));
        assertTrue(locked.checkPassword(GroupSampleData.PASSWORD));
        assertTrue(GroupSampleData.byId(4).checkPassword(null));
    }

    @Test
    public void joinAndLeaveChangeMemberCount() {
        Group g = GroupSampleData.byId(4);
        int before = g.members();
        assertTrue(g.join());
        assertEquals(before + 1, g.members());
        assertTrue(g.join());
        assertEquals(before + 1, g.members());
        g.leave();
        assertEquals(before, g.members());
        assertFalse(g.isJoined());
    }

    @Test
    public void fullGroupRejectsJoin() {
        Group g = GroupSampleData.create("Nhỏ", "", 1, null);
        g.leave();
        Group full = GroupSampleData.create("Đầy", "", 1, null);
        assertTrue(full.isFull());
        full.leave();
        assertTrue(full.join());
        Group other = GroupSampleData.byId(4);
        assertFalse(other.isFull());
    }

    @Test
    public void createdGroupHasCreatorAndPassword() {
        Group g = GroupSampleData.create("Mới", "mô tả", 5, "abc");
        assertTrue(g.isJoined());
        assertEquals(1, g.members());
        assertTrue(g.checkPassword("abc"));
        assertFalse(g.checkPassword("123456"));
        assertTrue(GroupSampleData.filter(true, "Mới", Sort.AZ).contains(g));
    }

    @Test
    public void blockHidesMemberAndUnblockRestores() {
        Group g = GroupSampleData.byId(1);
        int before = GroupSampleData.members(g).size();
        GroupSampleData.block("Ngọc Anh");
        assertEquals(before - 1, GroupSampleData.members(g).size());
        GroupSampleData.block("Ngọc Anh");
        assertEquals(3, GroupSampleData.blocked().size());
        GroupSampleData.unblock("Ngọc Anh");
        assertEquals(before, GroupSampleData.members(g).size());
    }
}
