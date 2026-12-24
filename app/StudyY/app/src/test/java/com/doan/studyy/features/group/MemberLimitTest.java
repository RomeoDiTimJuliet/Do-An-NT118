package com.doan.studyy.features.group;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.group.data.MemberLimit;

import org.junit.Test;

/** Số thành viên nhóm: 2..50, mặc định 50. */
public class MemberLimitTest {

    @Test
    public void boundsAreTwoToFifty() {
        assertEquals(2, MemberLimit.MIN);
        assertEquals(50, MemberLimit.MAX);
        assertEquals(50, MemberLimit.DEFAULT);
    }

    @Test
    public void validRange() {
        assertTrue(MemberLimit.isValid(2));
        assertTrue(MemberLimit.isValid(50));
        assertFalse(MemberLimit.isValid(1));
        assertFalse(MemberLimit.isValid(51));
        assertFalse(MemberLimit.isValid(500));
    }

    @Test
    public void parseReturnsDefaultWhenBlankAndMinusOneWhenGarbage() {
        assertEquals(50, MemberLimit.parse(""));
        assertEquals(50, MemberLimit.parse("  "));
        assertEquals(12, MemberLimit.parse(" 12 "));
        assertEquals(-1, MemberLimit.parse("abc"));
        assertEquals(-1, MemberLimit.parse("99999999999"));
    }

    @Test
    public void stepClampsInsideRange() {
        assertEquals(50, MemberLimit.step(50, +5));
        assertEquals(45, MemberLimit.step(50, -5));
        assertEquals(2, MemberLimit.step(3, -5));
        assertEquals(50, MemberLimit.step(48, +5));
        // giá trị ngoài khoảng (vd nhập tay 300) vẫn được kéo về khoảng hợp lệ
        assertEquals(50, MemberLimit.step(300, -5));
    }
}
