package com.doan.studyy.features.notifications;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.doan.studyy.features.notifications.data.NotificationPrefs;

import org.junit.Test;

public class NotificationPrefsTest {

    @Test
    public void disabledTypeIsNeverShown() {
        assertFalse(NotificationPrefs.shouldShow(false, false, false));
        assertFalse(NotificationPrefs.shouldShow(false, true, true));
    }

    @Test
    public void enabledTypeShownUnlessDndWhileStudying() {
        assertTrue(NotificationPrefs.shouldShow(true, false, true));
        assertTrue(NotificationPrefs.shouldShow(true, true, false));
        assertFalse(NotificationPrefs.shouldShow(true, true, true));
    }

    @Test
    public void pushTypesMapToTheirSwitch() {
        assertEquals(NotificationPrefs.KEY_FLASHCARD, NotificationPrefs.keyForType("flashcard"));
        assertEquals(NotificationPrefs.KEY_SCHEDULE, NotificationPrefs.keyForType("event"));
        assertEquals(NotificationPrefs.KEY_SCHEDULE, NotificationPrefs.keyForType("schedule"));
        assertNull(NotificationPrefs.keyForType("test"));
        assertNull(NotificationPrefs.keyForType(null));
    }
}
