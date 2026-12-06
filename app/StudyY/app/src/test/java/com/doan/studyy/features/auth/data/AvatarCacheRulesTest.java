package com.doan.studyy.features.auth.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AvatarCacheRulesTest {

    @Test
    public void newVersionGivesNewKey() {
        assertNotEquals(AvatarCacheRules.key(7, 100), AvatarCacheRules.key(7, 200));
        assertEquals("7", AvatarCacheRules.key(7, 0));
        assertEquals("7:100", AvatarCacheRules.key(7, 100));
    }

    @Test
    public void versionedEntryNeverExpires() {
        assertTrue(AvatarCacheRules.fresh(100, 0, Long.MAX_VALUE / 2));
    }

    @Test
    public void othersExpireAfterTtl() {
        long t0 = 1_000L;
        assertTrue(AvatarCacheRules.fresh(0, t0, t0 + AvatarCacheRules.OTHERS_TTL_MILLIS - 1));
        assertFalse(AvatarCacheRules.fresh(0, t0, t0 + AvatarCacheRules.OTHERS_TTL_MILLIS));
    }
}
