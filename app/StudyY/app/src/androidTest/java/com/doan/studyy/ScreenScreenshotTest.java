package com.doan.studyy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.view.Choreographer;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@RunWith(AndroidJUnit4.class)
public class ScreenScreenshotTest {
    @Test
    public void launchAndCaptureAll87NativeScreens() throws Exception {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Context context = instrumentation.getTargetContext();
        ScreenRegistry registry = ScreenRegistry.load(context);
        assertEquals(87, registry.primaryScreens().size());
        File directory = context.getExternalFilesDir("screenshots");
        assertNotNull(directory);
        assertTrue(directory.isDirectory() || directory.mkdirs());
        for (ScreenRegistry.Spec screen : registry.primaryScreens()) {
            Intent intent = new Intent(context, MainActivity.class)
                    .putExtra(ScreenRegistry.EXTRA_SCREEN_ID, screen.id);
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(intent)) {
                instrumentation.waitForIdleSync();
                scenario.onActivity(activity -> assertEquals(screen.id, activity.getScreenNavigator().currentScreenId()));
                CountDownLatch drawn = new CountDownLatch(1);
                instrumentation.runOnMainSync(() -> Choreographer.getInstance().postFrameCallback(first ->
                        Choreographer.getInstance().postFrameCallback(second -> drawn.countDown())));
                assertTrue("Frame was not drawn: " + screen.id, drawn.await(5, TimeUnit.SECONDS));
                instrumentation.waitForIdleSync();
                int rootId = context.getResources().getIdentifier(
                        ScreenRegistry.resourceName("screen_root_", screen.id), "id", context.getPackageName());
                onView(withId(rootId)).check(matches(isDisplayed()));
                Bitmap screenshot = instrumentation.getUiAutomation().takeScreenshot();
                assertNotNull("Screenshot failed: " + screen.id, screenshot);
                File output = new File(directory, ScreenRegistry.resourceName("screen_", screen.id) + ".png");
                try (FileOutputStream stream = new FileOutputStream(output)) {
                    assertTrue(screenshot.compress(Bitmap.CompressFormat.PNG, 100, stream));
                } finally {
                    screenshot.recycle();
                }
                assertTrue(screen.id, output.length() > 0);
            }
        }
    }
}
