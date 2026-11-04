package com.doan.studyy;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import org.hamcrest.Matcher;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

@RunWith(AndroidJUnit4.class)
public class StudyFlowTest {
    private static final String WAITING_ID = "422:716";
    private static final String RUNNING_ID = "422:730";
    private static final String PAUSED_ID = "422:740";
    private static final String SUMMARY_ID = "422:752";
    private static final String EXIT_DIALOG_ID = "422:300";
    private static final String EXAM_ID = "422:1033";
    private static final String EXAM_LIST_ID = "422:983";
    private static final String GOALS_SHEET_ID = "422:4205";

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final ScreenRegistry registry = ScreenRegistry.load(context);

    @Test
    public void studySessionTapsWaitingRunningPausedSummaryAndHome() {
        try (ActivityScenario<MainActivity> scenario = launchAt(ScreenRegistry.HOME_ID)) {
            clickRoute(scenario, ScreenRegistry.HOME_ID, "422:688");
            clickRoute(scenario, "422:688", WAITING_ID);
            clickRoute(scenario, WAITING_ID, RUNNING_ID);
            clickRoute(scenario, RUNNING_ID, PAUSED_ID);
            clickRoute(scenario, PAUSED_ID, SUMMARY_ID);
            clickRoute(scenario, SUMMARY_ID, ScreenRegistry.HOME_ID);
            scenario.onActivity(activity -> assertFalse(activity.getScreenNavigator().back()));
        }
    }

    @Test
    public void exitDialogSupportsContinueConfirmAndBack() {
        try (ActivityScenario<MainActivity> scenario = launchAt(EXAM_ID)) {
            clickRoute(scenario, EXAM_ID, EXIT_DIALOG_ID);
            clickRoute(scenario, EXIT_DIALOG_ID, EXAM_ID);
            onView(withId(screenRootId(EXIT_DIALOG_ID))).check(doesNotExist());

            clickRoute(scenario, EXAM_ID, EXIT_DIALOG_ID);
            pressBack();
            assertScreen(scenario, EXAM_ID);
            onView(withId(screenRootId(EXIT_DIALOG_ID))).check(doesNotExist());

            clickRoute(scenario, EXAM_ID, EXIT_DIALOG_ID);
            clickRoute(scenario, EXIT_DIALOG_ID, EXAM_LIST_ID);
            onView(withId(screenRootId(EXIT_DIALOG_ID))).check(doesNotExist());
            pressBack();
            assertScreen(scenario, ScreenRegistry.HOME_ID);
        }
    }

    @Test
    public void goalsSheetSupportsHandleBackAndSaveWithoutStackingOverlays() {
        try (ActivityScenario<MainActivity> scenario = launchAt(ScreenRegistry.HOME_ID)) {
            clickRoute(scenario, ScreenRegistry.HOME_ID, GOALS_SHEET_ID);
            clickRoute(scenario, GOALS_SHEET_ID, "node_422_4293", ScreenRegistry.HOME_ID);
            onView(withId(screenRootId(GOALS_SHEET_ID))).check(doesNotExist());

            clickRoute(scenario, ScreenRegistry.HOME_ID, GOALS_SHEET_ID);
            pressBack();
            assertScreen(scenario, ScreenRegistry.HOME_ID);
            onView(withId(screenRootId(GOALS_SHEET_ID))).check(doesNotExist());

            clickRoute(scenario, ScreenRegistry.HOME_ID, GOALS_SHEET_ID);
            clickRoute(scenario, GOALS_SHEET_ID, "node_422_4354", ScreenRegistry.HOME_ID);
            onView(withId(screenRootId(GOALS_SHEET_ID))).check(doesNotExist());
            scenario.onActivity(activity -> assertFalse(activity.getScreenNavigator().back()));
        }
    }

    @Test
    public void allPrimaryScreensAreReachableWithSingleEffectiveNavigationPerView() {
        assertEquals(87, registry.primaryScreens().size());

        Map<String, Set<String>> graph = new HashMap<>();
        for (ScreenRegistry.Spec screen : registry.all()) {
            Map<String, String> targetsByView = new HashMap<>();
            for (ScreenRegistry.Route route : screen.routes) {
                int viewId = context.getResources().getIdentifier(route.view, "id", context.getPackageName());
                assertTrue(screen.id + " / " + route.view + " has no native view", viewId != 0);
                if (!"navigate".equals(route.action)) {
                    continue;
                }
                assertNotNull(screen.id + " / " + route.target + " is not registered", registry.get(route.target));
                assertTrue(screen.id + " / " + route.view + " has multiple navigation targets",
                        !targetsByView.containsKey(route.view));
                targetsByView.put(route.view, route.target);
                graph.computeIfAbsent(screen.id, ignored -> new HashSet<>()).add(route.target);
            }
        }

        Set<String> reachable = new HashSet<>();
        ArrayDeque<String> pending = new ArrayDeque<>();
        reachable.add(ScreenRegistry.LOGIN_ID);
        pending.add(ScreenRegistry.LOGIN_ID);
        while (!pending.isEmpty()) {
            String current = pending.removeFirst();
            for (String target : graph.getOrDefault(current, Collections.emptySet())) {
                if (reachable.add(target)) {
                    pending.addLast(target);
                }
            }
        }

        for (ScreenRegistry.Spec screen : registry.primaryScreens()) {
            assertTrue(screen.id + " is unreachable from login", reachable.contains(screen.id));
        }
    }

    private ActivityScenario<MainActivity> launchAt(String screenId) {
        Intent intent = new Intent(context, MainActivity.class)
                .putExtra(ScreenRegistry.EXTRA_SCREEN_ID, screenId);
        return ActivityScenario.launch(intent);
    }

    private void clickRoute(ActivityScenario<MainActivity> scenario, String from, String to) {
        ScreenRegistry.Route matching = null;
        for (ScreenRegistry.Route route : registry.require(from).routes) {
            if ("navigate".equals(route.action) && to.equals(route.target)) {
                matching = route;
                break;
            }
        }
        assertNotNull("Missing navigation route " + from + " -> " + to, matching);
        clickRoute(scenario, from, matching.view, to);
    }

    private void clickRoute(ActivityScenario<MainActivity> scenario, String from, String viewName, String to) {
        assertScreen(scenario, from);
        int navigationCount = 0;
        for (ScreenRegistry.Route route : registry.require(from).routes) {
            if ("navigate".equals(route.action) && viewName.equals(route.view)) {
                navigationCount++;
                assertEquals(from + " / " + viewName + " navigates to the expected screen", to, route.target);
            }
        }
        assertEquals(from + " / " + viewName + " has one effective navigation target", 1, navigationCount);
        int viewId = context.getResources().getIdentifier(viewName, "id", context.getPackageName());
        assertTrue(from + " / " + viewName + " has no native view", viewId != 0);
        if ("page".equals(registry.require(from).kind)) {
            onView(withId(viewId)).perform(scrollTo(), click());
        } else {
            onView(withId(viewId)).perform(waitForStablePosition(), click());
        }
        assertScreen(scenario, to);
    }

    private ViewAction waitForStablePosition() {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isDisplayed();
            }

            @Override
            public String getDescription() {
                return "wait for the overlay control to stop moving";
            }

            @Override
            public void perform(UiController controller, View view) {
                int[] previous = new int[2];
                view.getLocationOnScreen(previous);
                long stableSince = SystemClock.uptimeMillis();
                long deadline = stableSince + 3000;
                while (SystemClock.uptimeMillis() < deadline) {
                    controller.loopMainThreadForAtLeast(40);
                    int[] current = new int[2];
                    view.getLocationOnScreen(current);
                    if (current[0] != previous[0] || current[1] != previous[1]) {
                        stableSince = SystemClock.uptimeMillis();
                        previous = current;
                    }
                    if (SystemClock.uptimeMillis() - stableSince >= 300) {
                        return;
                    }
                }
                throw new AssertionError("Overlay control did not reach a stable position");
            }
        };
    }

    private void assertScreen(ActivityScenario<MainActivity> scenario, String id) {
        AtomicReference<String> current = new AtomicReference<>();
        long deadline = SystemClock.uptimeMillis() + 3000;
        do {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> current.set(activity.getScreenNavigator().currentScreenId()));
            if (id.equals(current.get())) {
                break;
            }
            SystemClock.sleep(20);
        } while (SystemClock.uptimeMillis() < deadline);
        assertEquals("Expected destination after transition", id, current.get());
        onView(withId(screenRootId(id))).check(matches(isDisplayed()));
    }

    private int screenRootId(String screenId) {
        int rootId = context.getResources().getIdentifier(
                ScreenRegistry.resourceName("screen_root_", screenId), "id", context.getPackageName());
        assertTrue("Missing native screen root " + screenId, rootId != 0);
        return rootId;
    }
}
