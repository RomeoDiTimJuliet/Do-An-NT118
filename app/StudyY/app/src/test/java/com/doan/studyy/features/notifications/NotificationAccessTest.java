package com.doan.studyy.features.notifications;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.notifications.tracking.NotificationAccess;

import org.junit.Test;

public class NotificationAccessTest {

    @Test
    public void asksOnlyWhenDisabledAndNotAskedYet() {
        assertTrue(NotificationAccess.shouldPrompt(false, false));
        assertFalse(NotificationAccess.shouldPrompt(true, false));
        assertFalse(NotificationAccess.shouldPrompt(false, true));
    }
}
