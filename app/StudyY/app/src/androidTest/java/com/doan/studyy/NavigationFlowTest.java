package com.doan.studyy;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@RunWith(AndroidJUnit4.class)
public class NavigationFlowTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final ScreenRegistry registry = ScreenRegistry.load(context);

    @Test
    public void loginHomeModuleAndBackUseNativeRoutes() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(new Intent(context, MainActivity.class))) {
            assertScreen(scenario, ScreenRegistry.LOGIN_ID);
            clickRoute(ScreenRegistry.LOGIN_ID, ScreenRegistry.HOME_ID);
            assertScreen(scenario, ScreenRegistry.HOME_ID);
            scenario.onActivity(activity -> assertFalse(activity.getScreenNavigator().back()));
            clickRoute(ScreenRegistry.HOME_ID, "422:774");
            assertScreen(scenario, "422:774");
            scenario.onActivity(activity -> assertTrue(activity.onSupportNavigateUp()));
            assertScreen(scenario, ScreenRegistry.HOME_ID);
        }
    }

    @Test
    public void bottomNavigationDoesNotAccumulateDuplicateRoots() {
        Intent intent = new Intent(context, MainActivity.class).putExtra(ScreenRegistry.EXTRA_SCREEN_ID, ScreenRegistry.HOME_ID);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                activity.getScreenNavigator().navigate("422:774");
                activity.getScreenNavigator().navigate("422:983");
                activity.getScreenNavigator().navigate("422:1251");
                activity.getScreenNavigator().navigate("422:774");
                activity.getScreenNavigator().navigate("422:774");
                assertEquals("422:774", activity.getScreenNavigator().currentScreenId());
                assertTrue(activity.getScreenNavigator().back());
                assertEquals(ScreenRegistry.HOME_ID, activity.getScreenNavigator().currentScreenId());
                assertFalse(activity.getScreenNavigator().back());
            });
        }
    }

    @Test
    public void typedInputAndRouteRestoreAfterRecreationAndBack() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(new Intent(context, MainActivity.class))) {
            AtomicInteger inputId = new AtomicInteger();
            scenario.onActivity(activity -> {
                List<EditText> inputs = inputs(activity.findViewById(R.id.nav_host));
                assertTrue("Login must contain native EditText fields", inputs.size() >= 2);
                inputId.set(inputs.get(0).getId());
            });
            onView(withId(inputId.get())).perform(scrollTo(), replaceText("student@example.com"));
            closeSoftKeyboard();
            scenario.recreate();
            assertScreen(scenario, ScreenRegistry.LOGIN_ID);
            onView(withId(inputId.get())).check(matches(withText("student@example.com")));
            clickRoute(ScreenRegistry.LOGIN_ID, "422:570");
            scenario.onActivity(activity -> assertTrue(activity.getScreenNavigator().back()));
            assertScreen(scenario, ScreenRegistry.LOGIN_ID);
            onView(withId(inputId.get())).check(matches(withText("student@example.com")));
        }
    }

    @Test
    public void bundledRegistryMatchesEveryNativeLayoutAndRoute() {
        assertEquals(87, registry.primaryScreens().size());
        for (ScreenRegistry.Spec screen : registry.all()) {
            assertTrue(screen.id, context.getResources().getIdentifier(screen.layout, "layout", context.getPackageName()) != 0);
            assertEquals(screen.id, ScreenNavigator.arguments(screen.id).getString(ScreenRegistry.ARG_SCREEN_ID));
            for (ScreenRegistry.Route route : screen.routes) {
                assertTrue(screen.id + " / " + route.view,
                        context.getResources().getIdentifier(route.view, "id", context.getPackageName()) != 0);
                if ("navigate".equals(route.action)) {
                    assertNotNull(registry.get(route.target));
                }
            }
            Map<String, Integer> navigationRoutesByView = new HashMap<>();
            for (ScreenRegistry.Route route : screen.routes) {
                if ("navigate".equals(route.action)) {
                    String key = route.view;
                    int count = navigationRoutesByView.containsKey(key) ? navigationRoutesByView.get(key) : 0;
                    assertTrue(screen.id + " / " + key + " has multiple navigation targets",
                            count == 0);
                    navigationRoutesByView.put(key, count + 1);
                }
            }
        }
    }

    private void clickRoute(String from, String to) {
        ScreenRegistry.Route matching = null;
        for (ScreenRegistry.Route route : registry.require(from).routes) {
            if ("navigate".equals(route.action) && to.equals(route.target)) {
                matching = route;
                break;
            }
        }
        assertNotNull("Missing navigation route " + from + " -> " + to, matching);
        int id = context.getResources().getIdentifier(matching.view, "id", context.getPackageName());
        onView(withId(id)).perform(scrollTo(), click());
    }

    private void assertScreen(ActivityScenario<MainActivity> scenario, String id) {
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        scenario.onActivity(activity -> assertEquals(id, activity.getScreenNavigator().currentScreenId()));
    }

    private List<EditText> inputs(View root) {
        List<EditText> fields = new ArrayList<>();
        if (root instanceof EditText) {
            fields.add((EditText) root);
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int index = 0; index < group.getChildCount(); index++) {
                fields.addAll(inputs(group.getChildAt(index)));
            }
        }
        return fields;
    }
}
