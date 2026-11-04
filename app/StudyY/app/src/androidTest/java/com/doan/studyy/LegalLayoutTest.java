package com.doan.studyy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ScrollView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class LegalLayoutTest {
    private static final int VIEWPORT_WIDTH = 393;
    private static final int VIEWPORT_HEIGHT = 852;
    private static final long UI_TIMEOUT_MILLIS = 3000;

    @Test
    public void termsKeepHeaderAndCtaFixedAndRestoreInnerScrollAfterRecreation() {
        verifyLegalLayout(
                "422:3476", R.id.screen_root_422_3476, R.id.node_422_3486,
                new int[]{R.id.node_422_3478, R.id.node_422_3479, R.id.node_422_3483,
                        R.id.node_422_3484, R.id.node_422_3515, R.id.node_422_3517, R.id.node_422_3518},
                R.id.node_422_3490, R.id.node_422_3513, R.id.node_422_3514);
    }

    @Test
    public void privacyKeepsHeaderAndCtaFixedAndRestoresInnerScrollAfterRecreation() {
        verifyLegalLayout(
                "422:3519", R.id.screen_root_422_3519, R.id.node_422_3529,
                new int[]{R.id.node_422_3521, R.id.node_422_3522, R.id.node_422_3526,
                        R.id.node_422_3527, R.id.node_422_3561, R.id.node_422_3563, R.id.node_422_3564},
                R.id.node_422_3533, R.id.node_422_3559, R.id.node_422_3560);
    }

    private void verifyLegalLayout(String screenId, int rootId, int scrollId, int[] fixedIds,
            int introductionId, int lastHeadingId, int lastBodyId) {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent intent = new Intent(context, MainActivity.class)
                .putExtra(ScreenRegistry.EXTRA_SCREEN_ID, screenId);
        Map<Integer, Rect> fixedBounds = new LinkedHashMap<>();
        AtomicInteger savedScroll = new AtomicInteger();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(intent)) {
            awaitAssertions(scenario, activity -> {
                assertEquals(screenId, activity.getScreenNavigator().currentScreenId());
                ViewGroup root = requireRoot(activity, rootId);
                ScrollView scroll = requireScroll(root, scrollId);
                assertViewport(root, scroll);
                assertEquals("Legal content starts at the top", 0, scroll.getScrollY());
                assertTrue("Legal content must overflow the inner viewport", scroll.canScrollVertically(1));
                assertTrue(requireView(root, introductionId).getGlobalVisibleRect(new Rect()));
                assertFalse("Last section must start below the clipped viewport",
                        requireView(root, lastHeadingId).getGlobalVisibleRect(new Rect()));
                for (int fixedId : fixedIds) {
                    View fixed = requireView(root, fixedId);
                    assertSame("Header and CTA stay outside the inner ScrollView", root, fixed.getParent());
                    assertTrue(fixed.getGlobalVisibleRect(new Rect()));
                    fixedBounds.put(fixedId, screenBounds(fixed));
                }
            });

            scenario.onActivity(activity -> {
                ScrollView scroll = requireScroll(requireRoot(activity, rootId), scrollId);
                scroll.scrollTo(0, scroll.getChildAt(0).getHeight());
            });
            awaitAssertions(scenario, activity -> {
                ViewGroup root = requireRoot(activity, rootId);
                ScrollView scroll = requireScroll(root, scrollId);
                assertViewport(root, scroll);
                assertTrue("Only inner legal content scrolls", scroll.getScrollY() > 0);
                assertFalse("scrollTo reaches the legal content bottom", scroll.canScrollVertically(1));
                assertFixedBounds(root, fixedBounds);
                assertFalse("Scrolled introduction is clipped above the header boundary",
                        requireView(root, introductionId).getGlobalVisibleRect(new Rect()));
                assertVisibleInside(scroll, requireView(root, lastHeadingId));
                assertVisibleInside(scroll, requireView(root, lastBodyId));
                assertVisibleContentClipped(scroll, (ViewGroup) scroll.getChildAt(0));
            });

            scenario.onActivity(activity -> {
                ScrollView scroll = requireScroll(requireRoot(activity, rootId), scrollId);
                scroll.scrollTo(0, scroll.getScrollY() / 2);
                savedScroll.set(scroll.getScrollY());
                assertTrue("Save a nonzero transient reading position", savedScroll.get() > 0);
                assertTrue("Saved reading position is not just the bottom clamp", scroll.canScrollVertically(1));
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.recreate();
            awaitAssertions(scenario, activity -> {
                assertEquals(screenId, activity.getScreenNavigator().currentScreenId());
                ViewGroup root = requireRoot(activity, rootId);
                ScrollView scroll = requireScroll(root, scrollId);
                assertViewport(root, scroll);
                assertEquals("Inner legal reading position survives recreation", savedScroll.get(), scroll.getScrollY());
                assertFixedBounds(root, fixedBounds);
                assertVisibleContentClipped(scroll, (ViewGroup) scroll.getChildAt(0));
            });
        }
    }

    private ViewGroup requireRoot(MainActivity activity, int rootId) {
        View root = activity.findViewById(rootId);
        assertNotNull("Native legal screen root exists", root);
        assertTrue("Native legal screen root is a ViewGroup", root instanceof ViewGroup);
        for (ViewParent ancestor = root.getParent(); ancestor != null; ancestor = ancestor.getParent()) {
            assertFalse("The whole legal screen must not be wrapped in another ScrollView",
                    ancestor instanceof ScrollView || ancestor instanceof androidx.core.widget.NestedScrollView);
        }
        return (ViewGroup) root;
    }

    private ScrollView requireScroll(ViewGroup root, int scrollId) {
        View view = requireView(root, scrollId);
        assertTrue("Legal body uses android.widget.ScrollView", view instanceof ScrollView);
        assertSame("Inner ScrollView is a direct screen child", root, view.getParent());
        ScrollView scroll = (ScrollView) view;
        assertEquals("Native ScrollView has a single content container", 1, scroll.getChildCount());
        assertTrue(scroll.getChildAt(0) instanceof ViewGroup);
        return scroll;
    }

    private View requireView(View root, int viewId) {
        View view = root.findViewById(viewId);
        assertNotNull("Required legal node " + viewId, view);
        return view;
    }

    private void assertViewport(ViewGroup root, ScrollView scroll) {
        assertTrue("Legal root is laid out", root.isLaidOut() && root.getWidth() > 0);
        float scale = root.getWidth() / (float) VIEWPORT_WIDTH;
        assertEquals("Reference viewport is 393x852", VIEWPORT_HEIGHT * scale, root.getHeight(), 1f);
        assertEquals(0, root.getScrollY());
        assertEquals(0, scroll.getLeft());
        assertEquals(root.getWidth(), scroll.getWidth());
        assertEquals("Legal viewport starts below the fixed header", 100 * scale, scroll.getTop(), 1f);
        assertEquals("Legal viewport ends above the fixed CTA", 772 * scale, scroll.getBottom(), 1f);
        assertTrue("Legal viewport clips descendants", scroll.getClipChildren());
        assertTrue("Legal viewport clips to its padding", scroll.getClipToPadding());
        Rect visible = new Rect();
        assertTrue("Inner legal viewport is visible", scroll.getGlobalVisibleRect(visible));
        assertEquals(scroll.getWidth(), visible.width());
        assertEquals(scroll.getHeight(), visible.height());
    }

    private void assertFixedBounds(ViewGroup root, Map<Integer, Rect> fixedBounds) {
        for (Map.Entry<Integer, Rect> fixed : fixedBounds.entrySet()) {
            View view = requireView(root, fixed.getKey());
            assertSame(root, view.getParent());
            assertTrue("Fixed legal chrome stays visible", view.getGlobalVisibleRect(new Rect()));
            assertEquals("Header and CTA bounds must not move: " + fixed.getKey(),
                    fixed.getValue(), screenBounds(view));
        }
    }

    private Rect screenBounds(View view) {
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        return new Rect(location[0], location[1], location[0] + view.getWidth(), location[1] + view.getHeight());
    }

    private void assertVisibleInside(ScrollView scroll, View section) {
        Rect viewport = new Rect();
        Rect visible = new Rect();
        assertTrue(scroll.getGlobalVisibleRect(viewport));
        assertTrue("Last legal section becomes visible after scrolling", section.getGlobalVisibleRect(visible));
        assertTrue("Visible legal section stays inside y100..772", viewport.contains(visible));
    }

    private void assertVisibleContentClipped(ScrollView scroll, ViewGroup content) {
        Rect viewport = new Rect();
        assertTrue(scroll.getGlobalVisibleRect(viewport));
        for (int childIndex = 0; childIndex < content.getChildCount(); childIndex++) {
            View child = content.getChildAt(childIndex);
            Rect visible = new Rect();
            if (child.getGlobalVisibleRect(visible)) {
                assertTrue("Legal content must not draw over fixed header or CTA", viewport.contains(visible));
            }
        }
    }

    private void awaitAssertions(ActivityScenario<MainActivity> scenario,
            ActivityScenario.ActivityAction<MainActivity> assertions) {
        AtomicReference<AssertionError> failure = new AtomicReference<>();
        long deadline = SystemClock.uptimeMillis() + UI_TIMEOUT_MILLIS;
        do {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            failure.set(null);
            scenario.onActivity(activity -> {
                try {
                    assertions.perform(activity);
                } catch (AssertionError assertion) {
                    failure.set(assertion);
                }
            });
            if (failure.get() == null) {
                return;
            }
            SystemClock.sleep(20);
        } while (SystemClock.uptimeMillis() < deadline);
        throw failure.get();
    }
}
